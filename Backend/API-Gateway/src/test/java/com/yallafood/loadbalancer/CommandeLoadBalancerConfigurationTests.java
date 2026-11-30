package com.yallafood.loadbalancer;

import java.util.List;
import java.util.Objects;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.cloud.client.DefaultServiceInstance;
import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.loadbalancer.DefaultRequest;
import org.springframework.cloud.client.loadbalancer.Request;
import org.springframework.cloud.client.loadbalancer.Response;
import org.springframework.cloud.loadbalancer.core.ReactorServiceInstanceLoadBalancer;
import org.springframework.cloud.loadbalancer.core.ServiceInstanceListSupplier;
import reactor.core.publisher.Flux;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class CommandeLoadBalancerConfigurationTests {

    @Test
    void alternatesInstancesStartingWithTheLowestPort() {
        ServiceInstanceListSupplier supplier = mock(ServiceInstanceListSupplier.class);
        when(supplier.get(any())).thenReturn(Flux.just(List.of(
                instanceOnPort(8083),
                instanceOnPort(8081))));
        @SuppressWarnings("unchecked")
        ObjectProvider<ServiceInstanceListSupplier> supplierProvider = mock(ObjectProvider.class);
        when(supplierProvider.getObject()).thenReturn(supplier);
        ReactorServiceInstanceLoadBalancer loadBalancer =
                new CommandeLoadBalancerConfiguration().commandeServiceLoadBalancer(supplierProvider);
        Request<Object> request = new DefaultRequest<>(new Object());

        assertThat(choosePort(loadBalancer, request)).isEqualTo(8081);
        assertThat(choosePort(loadBalancer, request)).isEqualTo(8083);
        assertThat(choosePort(loadBalancer, request)).isEqualTo(8081);
        assertThat(choosePort(loadBalancer, request)).isEqualTo(8083);
    }

    private int choosePort(ReactorServiceInstanceLoadBalancer loadBalancer, Request<?> request) {
        Response<ServiceInstance> response = loadBalancer.choose(request).block();
        return Objects.requireNonNull(Objects.requireNonNull(response).getServer()).getPort();
    }

    private ServiceInstance instanceOnPort(int port) {
        return new DefaultServiceInstance("COMMANDE-SERVICE:" + port, "COMMANDE-SERVICE", "localhost", port, false);
    }
}
