Feature: Supply Outbox Events and Stock Guardrails
  As a restaurant inventory service
  I want domain stock movements and low-stock events to emit consistent integration payloads and enforce stock invariants
  So that downstream operations alerts never duplicate or reflect negative inventory

  Scenario: Translate minimum stock domain event into an integration event for Outbox relay
    Given a minimum stock domain event for supply id 7, name "Soy Sauce", stock 2, minimum 5, and restaurant 12
    When the inventory event handler processes the domain event
    Then a SupplyMinimumStockReached integration event is published for restaurant 12 with stock 2

  Scenario: Apply stock entry movement without triggering minimum stock alert
    Given an active supply "Jasmine Rice" with stock 10 and minimum 5
    When a stock entry of 5 units is applied to the active supply
    Then the active supply stock becomes 15 without low-stock alerts

  Scenario: Reject stock exit movement exceeding current stock
    Given an active supply "Jasmine Rice" with stock 10 and minimum 5
    When a stock exit of 15 units is attempted on the active supply
    Then the stock movement is rejected with error "Current stock cannot be negative."
