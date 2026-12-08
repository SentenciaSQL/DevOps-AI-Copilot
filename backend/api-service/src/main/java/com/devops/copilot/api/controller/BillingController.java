package com.devops.copilot.api.controller;

import com.devops.copilot.api.dto.TenancyDtos;
import com.devops.copilot.api.service.SubscriptionBillingService;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/billing")
public class BillingController {

    private final SubscriptionBillingService billingService;

    public BillingController(SubscriptionBillingService billingService) {
        this.billingService = billingService;
    }

    @GetMapping("/plans")
    public List<TenancyDtos.PlanResponse> plans() {
        return billingService.listPlans();
    }

    @GetMapping("/subscription")
    public TenancyDtos.SubscriptionResponse subscription() {
        return billingService.currentSubscription();
    }

    @PostMapping("/subscription/change-plan")
    public TenancyDtos.SubscriptionResponse changePlan(@RequestBody TenancyDtos.ChangePlanRequest request) {
        return billingService.changePlan(request);
    }

    @PostMapping("/stripe/checkout")
    public TenancyDtos.StripeCheckoutResponse checkout(@RequestBody TenancyDtos.StripeCheckoutRequest request) {
        return billingService.createCheckout(request);
    }

    @PostMapping("/stripe/webhook")
    public Map<String, Object> webhook(@RequestBody Map<String, Object> event) {
        return billingService.handleStripeWebhook(event);
    }
}
