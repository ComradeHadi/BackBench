// The JS bundle is only the fallback for browsers without WasmGC. Terser needs tens of minutes on
// the multi-megabyte Compose bundle, so it is skipped; the laptop serves every file gzip-compressed.
config.optimization = config.optimization || {};
config.optimization.minimize = false;
// Source maps are not shipped to phones.
config.devtool = false;
