package io.github.alvarobem.opoagent.ingestion.adapter.out.boe;

import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.service.annotation.GetExchange;
import org.springframework.web.service.annotation.HttpExchange;

/**
 * Declarative HTTP client of the BOE consolidated legislation API. Everything is requested as XML, so one parser
 * handles every response (error bodies are XML whatever {@code Accept} says). Returns raw bodies; parsing and error
 * translation belong to {@link BoeLegislacionAdapter}.
 */
@HttpExchange(url = "/id/{id}", accept = "application/xml")
interface BoeApi {

    @GetExchange("/metadatos")
    String metadatos(@PathVariable("id") String normaId);

    @GetExchange("/texto/indice")
    String indice(@PathVariable("id") String normaId);

    @GetExchange("/texto/bloque/{bloqueId}")
    String bloque(@PathVariable("id") String normaId, @PathVariable("bloqueId") String bloqueId);
}
