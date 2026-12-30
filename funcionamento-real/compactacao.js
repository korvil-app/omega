import {compactarSemPerda,descompactarProvar} from "./nucleo.js";
export {compactarSemPerda,descompactarProvar};
// Camadas: dedup -> delta -> zstd/brotli/xz escolhendo menor -> manifesto SHA-256 -> prova. Quantizacao so copia de pesos.
