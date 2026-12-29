# Spike: local ONNX embeddings (P1-10)

Date: 2026-12-29. Throwaway proof, not committed: a scratch Maven project with only `spring-ai-transformers` (BOM 2.1.1), run on JDK 25.0.5, macOS arm64.

## Answer

Yes. `multilingual-e5-small` loads and embeds under Spring AI 2.1.1 on Java 25. One `query:` and one `passage:` text each returned 384 floats.

## Model

- Source: `intfloat/multilingual-e5-small` on Hugging Face. License: MIT.
- Files used: `onnx/model.onnx` (470 MB, fp32) and `tokenizer.json` (17 MB). The repo also has quantised variants (`model_qint8_avx512_vnni.onnx`, `model_O4.onnx`); not tested.

## How Spring AI loads it

- `TransformersEmbeddingModel` takes `setModelResource` and `setTokenizerResource` (`classpath:`, `file:` or `https:`), then `afterPropertiesSet()`. Spring Boot properties: `spring.ai.embedding.transformer.onnx.model-uri` and `spring.ai.embedding.transformer.tokenizer.uri`. Remote files are cached in `${java.io.tmpdir}/spring-ai-onnx-model` by default.
- `tokenizerOptions` `padding=true` is needed for batches (otherwise "ragged array" errors).
- Prefixes: the model does not add them. Our code must prepend `query: ` / `passage: ` before calling `embed` (same pooling as the default model; the default output name `last_hidden_state` worked).

## Measurements

- Load: 1.7 s. First two embeds: 7.2 s (warm-up, includes native library loading). Steady state: 100 passages of about 45 words in 0.76 s (batches of 16).
- Cosine between the sample query and passage: 0.88.
- Corpus estimate: 823 fragments in force, so about 6 s of embedding on this machine.
- Dependency footprint: classpath 183 MB (`spring-ai-transformers`, `onnxruntime` 1.21.1, DJL `tokenizers` 0.36.0 and transitive jars).
- Surprise: on first use DJL downloaded 207 MB of native PyTorch libraries into `~/.djl.ai` (libtorch 2.7.1). It happens at runtime, from the internet.

## Consequences

- Image size: model 470 MB + jars about 180 MB + DJL natives about 200 MB. Docker image grows by roughly 0.8-0.9 GB unless the model is mounted as a volume.
- CI and Compose: the model must be cached or mounted, and `~/.djl.ai` must be cached or pre-populated, otherwise the first run needs network access.
- Open for the developer: check whether the tokenizer really needs the PyTorch natives (it may be avoidable by setting `DJL_OFFLINE`/an exclusion) and whether the quantised model keeps eval quality. Neither was verified here.

## Dependency to add (approved 2026-12-29)

`org.springframework.ai:spring-ai-transformers` (version from the BOM) in P1-11.
