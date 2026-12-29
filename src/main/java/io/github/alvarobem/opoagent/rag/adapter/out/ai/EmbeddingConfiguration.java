package io.github.alvarobem.opoagent.rag.adapter.out.ai;

import io.github.alvarobem.opoagent.rag.application.port.out.EmbeddingPort;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.transformers.TransformersEmbeddingModel;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;

import java.util.Map;

/**
 * Local ONNX embeddings. The model is {@code @Lazy}: it downloads and loads (470 MB) the first time something
 * embeds, so a context that never embeds, such as every test of full-text search, never pays for it.
 */
@Configuration(proxyBeanMethods = false)
class EmbeddingConfiguration {

    @Bean
    @Lazy
    EmbeddingModel embeddingModel(@Value("${opo.rag.embedding.model-uri}") String modelUri,
                                  @Value("${opo.rag.embedding.tokenizer-uri}") String tokenizerUri,
                                  @Value("${opo.rag.embedding.cache-dir}") String cacheDir) throws Exception {
        var model = new TransformersEmbeddingModel();
        model.setModelResource(modelUri);
        model.setTokenizerResource(tokenizerUri);
        model.setResourceCacheDirectory(cacheDir);
        // Without padding, a batch of texts of different length fails with "ragged array" (spike P1-10).
        model.setTokenizerOptions(Map.of("padding", "true"));
        model.afterPropertiesSet();
        return model;
    }

    @Bean
    EmbeddingPort embeddingPort(@Lazy EmbeddingModel model) {
        return new SpringAiEmbeddingAdapter(model);
    }
}
