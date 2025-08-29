package com.bajajfinserv.webhook.runner;

import com.bajajfinserv.webhook.model.WebhookResponse;
import com.bajajfinserv.webhook.service.WebhookService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

@Component
public class WebhookRunner implements ApplicationRunner {
    
    private static final Logger logger = LoggerFactory.getLogger(WebhookRunner.class);
    
    @Autowired
    private WebhookService webhookService;
    
    @Value("${user.reg-no}")
    private String userRegNo;
    
    @Override
    public void run(ApplicationArguments args) throws Exception {
        logger.info("=== Starting Bajaj Finserv Health Webhook Application ===");
        
        try {
            logger.info("Step 1: Generating webhook...");
            WebhookResponse webhookResponse = webhookService.generateWebhook();
            
            if (webhookResponse == null || webhookResponse.getWebhook() == null || webhookResponse.getAccessToken() == null) {
                logger.error("Invalid webhook response received");
                throw new RuntimeException("Invalid webhook response");
            }
            
            logger.info("Step 2: Determining SQL question based on registration number...");
            int questionNumber = webhookService.determineQuestionNumber(userRegNo);
            
            logger.info("Step 3: Solving SQL problem...");
            String sqlSolution = webhookService.solveSqlProblem(questionNumber);
            
            logger.info("Step 4: Submitting solution to webhook...");
            webhookService.submitSolution(
                webhookResponse.getWebhook(), 
                webhookResponse.getAccessToken(), 
                sqlSolution
            );
            
            logger.info("=== Webhook workflow completed successfully ===");
            
        } catch (Exception e) {
            logger.error("Error occurred during webhook workflow execution", e);
            throw e;
        }
    }
}