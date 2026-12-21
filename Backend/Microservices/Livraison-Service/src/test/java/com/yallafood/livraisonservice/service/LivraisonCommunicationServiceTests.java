package com.yallafood.livraisonservice.service;

import com.yallafood.livraisonservice.client.CommandeClient;
import com.yallafood.livraisonservice.dto.CommandeValidationRequest;
import com.yallafood.livraisonservice.dto.CommandeValidationResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;


import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LivraisonCommunicationServiceTests {

    @Mock
    private CommandeClient commandeClient;

    @InjectMocks
    private LivraisonCommunicationService service;

}
