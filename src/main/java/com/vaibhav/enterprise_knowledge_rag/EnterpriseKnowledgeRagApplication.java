package com.vaibhav.enterprise_knowledge_rag;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@ConfigurationPropertiesScan
@SpringBootApplication
public class EnterpriseKnowledgeRagApplication {

	public static void main(String[] args) {
		SpringApplication.run(EnterpriseKnowledgeRagApplication.class, args);
	}

}
