package dev.marcos.ingestionservice;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.test.context.DynamicPropertyRegistrar;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;

@TestConfiguration(proxyBeanMethods = false)
public class StorageContainerConfiguration {

    @Bean
    GenericContainer<?> storageContainer() {
        return new GenericContainer<>("cgr.dev/chainguard/minio:latest")
                .withEnv("MINIO_ROOT_USER", "minioadmin")
                .withEnv("MINIO_ROOT_PASSWORD", "minioadmin")
                .withCommand("server", "/tmp/data")
                .withExposedPorts(9000)
                .waitingFor(Wait.forHttp("/minio/health/ready").forPort(9000));
    }

    @Bean
    DynamicPropertyRegistrar storageProperties(GenericContainer<?> storageContainer) {
        return registry -> registry.add(
                "leairning.storage.endpoint",
                () -> "http://" + storageContainer.getHost() + ":" + storageContainer.getMappedPort(9000)
        );
    }
}
