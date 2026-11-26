package aurora.supply_wok.platform.inventory.acceptance;

import aurora.supply_wok.platform.inventory.application.internal.eventhandlers.SupplyMinimumStockReachedEventHandler;
import aurora.supply_wok.platform.inventory.domain.model.aggregates.Supply;
import aurora.supply_wok.platform.inventory.domain.model.events.SupplyMinimumStockReachedEvent;
import aurora.supply_wok.platform.inventory.domain.model.valueobjects.EMovementType;
import aurora.supply_wok.platform.inventory.domain.model.valueobjects.EUnitOfMeasure;
import aurora.supply_wok.platform.inventory.interfaces.events.SupplyMinimumStockReachedIntegrationEvent;
import io.cucumber.java.Before;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.springframework.context.ApplicationEventPublisher;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;

public class SupplyOutboxEventsSteps {

    private ApplicationEventPublisher eventPublisher;
    private SupplyMinimumStockReachedEventHandler eventHandler;
    private SupplyMinimumStockReachedEvent domainEvent;
    private Supply activeSupply;
    private Exception lastException;

    @Before
    public void setUp() {
        eventPublisher = Mockito.mock(ApplicationEventPublisher.class);
        eventHandler = new SupplyMinimumStockReachedEventHandler(eventPublisher);
        lastException = null;
    }

    @Given("a minimum stock domain event for supply id {long}, name {string}, stock {int}, minimum {int}, and restaurant {long}")
    public void aMinimumStockDomainEvent(Long supplyId, String name, int stock, int minimum, Long restaurantId) {
        domainEvent = new SupplyMinimumStockReachedEvent(supplyId, name, stock, minimum, restaurantId);
    }

    @When("the inventory event handler processes the domain event")
    public void theInventoryEventHandlerProcessesTheDomainEvent() {
        eventHandler.on(domainEvent);
    }

    @Then("a SupplyMinimumStockReached integration event is published for restaurant {long} with stock {int}")
    public void integrationEventIsPublished(Long restaurantId, int expectedStock) {
        var captor = ArgumentCaptor.forClass(SupplyMinimumStockReachedIntegrationEvent.class);
        verify(eventPublisher).publishEvent(captor.capture());
        var published = captor.getValue();
        assertThat(published.restaurantId()).isEqualTo(restaurantId);
        assertThat(published.currentStock()).isEqualTo(expectedStock);
    }

    @Given("an active supply {string} with stock {int} and minimum {int}")
    public void anActiveSupplyWithStockAndMinimum(String name, int stock, int minimum) {
        activeSupply = new Supply(1L, name, EUnitOfMeasure.Kilograms, stock, minimum, "Grains");
        activeSupply.setId(30L);
        activeSupply.clearDomainEvents();
    }

    @When("a stock entry of {int} units is applied to the active supply")
    public void aStockEntryIsApplied(int amount) {
        activeSupply.applyMovement(EMovementType.Entry, amount);
    }

    @When("a stock exit of {int} units is attempted on the active supply")
    public void aStockExitIsAttempted(int amount) {
        try {
            activeSupply.applyMovement(EMovementType.Exit, amount);
        } catch (Exception ex) {
            lastException = ex;
        }
    }

    @Then("the active supply stock becomes {int} without low-stock alerts")
    public void activeSupplyStockBecomesWithoutLowStockAlerts(int expectedStock) {
        assertThat(lastException).isNull();
        assertThat(activeSupply.getCurrentStock()).isEqualTo(expectedStock);
        assertThat(activeSupply.domainEvents())
                .noneMatch(event -> event instanceof SupplyMinimumStockReachedEvent);
    }

    @Then("the stock movement is rejected with error {string}")
    public void stockMovementIsRejectedWithError(String expectedMessage) {
        assertThat(lastException).isInstanceOf(IllegalArgumentException.class);
        assertThat(lastException.getMessage()).isEqualTo(expectedMessage);
    }
}
