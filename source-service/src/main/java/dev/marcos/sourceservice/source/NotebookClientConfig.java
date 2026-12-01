package dev.marcos.sourceservice.source;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
class NotebookClientConfig {

    @Bean
    RestClient notebookClient(@Value("${leairning.notebook-url}") String notebookUrl) {
        return RestClient.builder().baseUrl(notebookUrl).build();
    }

}