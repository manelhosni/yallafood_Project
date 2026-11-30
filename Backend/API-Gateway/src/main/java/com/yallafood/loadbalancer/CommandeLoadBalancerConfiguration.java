package com.yallafood.loadbalancer;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.loadbalancer.DefaultResponse;
import org.springframework.cloud.client.loadbalancer.EmptyResponse;
import org.springframework.cloud.client.loadbalancer.Response;
import org.springframework.cloud.loadbalancer.core.ReactorServiceInstanceLoadBalancer;
import org.springframework.cloud.loadbalancer.core.ServiceInstanceListSupplier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.beans.factory.ObjectProvider;

@Configuration(proxyBeanMethods = false)
public class CommandeLoadBalancerConfiguration {

    @Bean
    ReactorServiceInstanceLoadBalancer commandeServiceLoadBalancer(
            ObjectProvider<ServiceInstanceListSupplier> supplierProvider) {
        AtomicInteger position = new AtomicInteger();
        return request -> supplierProvider.getObject().get(request)
                .next()
                .map(instances -> chooseInstance(instances, position));
    }

    private Response<ServiceInstance> chooseInstance(List<ServiceInstance> instances, AtomicInteger position) {
        if (instances.isEmpty()) {
            return new EmptyResponse();
        }

        List<ServiceInstance> orderedInstances = new ArrayList<>(instances);
        orderedInstances.sort(Comparator.comparingInt(ServiceInstance::getPort));
        int index = Math.floorMod(position.getAndIncrement(), orderedInstances.size());
        return new DefaultResponse(orderedInstances.get(index));
    }
}
