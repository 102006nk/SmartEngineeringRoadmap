package com.smartengineering.backend.ai.service;

import java.net.URI;
import java.util.concurrent.CompletableFuture;

public interface ResourceUrlVerifier {

    boolean supports(URI uri);

    CompletableFuture<Boolean> verify(URI uri);
}
