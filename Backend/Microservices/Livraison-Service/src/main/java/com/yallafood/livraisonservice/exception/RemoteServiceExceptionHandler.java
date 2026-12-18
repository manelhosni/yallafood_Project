package com.yallafood.livraisonservice.exception;

import feign.FeignException;
import feign.codec.DecodeException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class RemoteServiceExceptionHandler {

    @ExceptionHandler(DecodeException.class)
    public ProblemDetail handleDecodeException(DecodeException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_GATEWAY, "Réponse invalide du service distant.");
    }

    @ExceptionHandler(FeignException.class)
    public ResponseEntity<ProblemDetail> handleFeignException(FeignException exception) {
        int remoteStatus = exception.status();
        HttpStatus status = remoteStatus == 404
                ? HttpStatus.NOT_FOUND
                : remoteStatus >= 400 && remoteStatus < 500 && HttpStatus.resolve(remoteStatus) != null
                        ? HttpStatus.valueOf(remoteStatus)
                        : HttpStatus.SERVICE_UNAVAILABLE;
        String detail = switch (status) {
            case NOT_FOUND -> "La ressource demandée dans le service distant est introuvable.";
            case SERVICE_UNAVAILABLE -> "Le service distant est indisponible.";
            default -> "Le service distant a refusé la requête.";
        };
        return ResponseEntity.status(status).body(ProblemDetail.forStatusAndDetail(status, detail));
    }
}
