// KORVIL Ponte Tuya — Cloudflare Worker
// A pagina do Fone Casa chama:
//   https://SUA-PONTE.workers.dev/lampada?estado=on&chave=SUA_CHAVE
//   https://SUA-PONTE.workers.dev/plugue?estado=off&chave=SUA_CHAVE
// Segredos no Worker (nunca no repositorio nem no chat):
//   TUYA_CLIENT_ID, TUYA_CLIENT_SECRET, LAMPADA_ID, PLUGUE_ID, CHAVE_PONTE
// Opcionais: TUYA_ENDPOINT, LAMPADA_CODIGO, PLUGUE_CODIGO

const enc = new TextEncoder();

function hex(buffer) {
  return [...new Uint8Array(buffer)].map(b => b.toString(16).padStart(2, "0")).join("");
}

async function sha256(texto) {
  return hex(await crypto.subtle.digest("SHA-256", enc.encode(texto)));
}

async function hmacSha256(chave, texto) {
  const k = await crypto.subtle.importKey(
    "raw", enc.encode(chave), { name: "HMAC", hash: "SHA-256" }, false, ["sign"]);
  return hex(await crypto.subtle.sign("HMAC", k, enc.encode(texto))).toUpperCase();
}

async function chamarTuya(env, metodo, caminho, corpo, token) {
  const t = Date.now().toString();
  const corpoTexto = corpo ? JSON.stringify(corpo) : "";
  const stringToSign = [metodo, await sha256(corpoTexto), "", caminho].join("\n");
  const sign = await hmacSha256(
    env.TUYA_CLIENT_SECRET,
    env.TUYA_CLIENT_ID + (token || "") + t + stringToSign);
  const headers = {
    "client_id": env.TUYA_CLIENT_ID,
    "sign": sign,
    "sign_method": "HMAC-SHA256",
    "t": t,
    "Content-Type": "application/json",
  };
  if (token) headers["access_token"] = token;
  const endpoint = (env.TUYA_ENDPOINT || "https://openapi.tuyaus.com").replace(/\/$/, "");
  const resp = await fetch(endpoint + caminho, {
    method: metodo,
    headers,
    body: corpo ? corpoTexto : undefined,
  });
  return resp.json();
}

export default {
  async fetch(request, env) {
    const url = new URL(request.url);
    const cors = { "Access-Control-Allow-Origin": "*", "Content-Type": "application/json" };
    if (request.method === "OPTIONS") {
      return new Response(null, { headers: { ...cors, "Access-Control-Allow-Methods": "GET,POST,OPTIONS" } });
    }
    const aparelho = url.pathname.replace(/\//g, "");
    const config = {
      lampada: { id: env.LAMPADA_ID, codigo: env.LAMPADA_CODIGO || "switch_led" },
      plugue: { id: env.PLUGUE_ID, codigo: env.PLUGUE_CODIGO || "switch_1" },
    }[aparelho];
    if (!config) {
      return new Response(JSON.stringify({ ok: false, erro: "usa /lampada ou /plugue" }),
        { status: 404, headers: cors });
    }
    if (!env.CHAVE_PONTE || url.searchParams.get("chave") !== env.CHAVE_PONTE) {
      return new Response(JSON.stringify({ ok: false, erro: "chave errada" }),
        { status: 401, headers: cors });
    }
    const estado = (url.searchParams.get("estado") || "").toLowerCase();
    if (!["on", "off", "ligado", "desligado", "true", "false"].includes(estado)) {
      return new Response(JSON.stringify({ ok: false, erro: "estado=on ou estado=off" }),
        { status: 400, headers: cors });
    }
    const ligar = ["on", "ligado", "true"].includes(estado);
    try {
      const tokenResp = await chamarTuya(env, "GET", "/v1.0/token?grant_type=1", null, null);
      const token = tokenResp && tokenResp.result && tokenResp.result.access_token;
      if (!token) {
        return new Response(JSON.stringify({ ok: false, etapa: "token", tuya: tokenResp }),
          { status: 502, headers: cors });
      }
      const comando = await chamarTuya(
        env, "POST", `/v1.0/iot-03/devices/${config.id}/commands`,
        { commands: [{ code: config.codigo, value: ligar }] }, token);
      return new Response(JSON.stringify({
        ok: !!(comando && comando.success), aparelho, ligar, tuya: comando,
      }), { headers: cors });
    } catch (e) {
      return new Response(JSON.stringify({ ok: false, erro: String(e) }),
        { status: 502, headers: cors });
    }
  },
};
