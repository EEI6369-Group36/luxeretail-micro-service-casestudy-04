package lk.ac.ousl.cloud.order_service.client;

import lk.ac.ousl.cloud.order_service.exception.DownstreamServiceException;
import lk.ac.ousl.cloud.order_service.exception.OutOfStockException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

/** Checks how Order Service reacts to each kind of answer from Inventory Service. */
class InventoryClientTest {

    private static final String BASE = "http://inventory";

    private MockRestServiceServer server;
    private InventoryClient client;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        client = new InventoryClient(builder, BASE);
    }

    @Test
    void reserveSendsTheOrderLineAndReturnsTheReservation() {
        server.expect(requestTo(BASE + "/api/inventory/reservations"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(jsonPath("$.sku").value("SKU-1"))
                .andExpect(jsonPath("$.quantity").value(2))
                .andExpect(jsonPath("$.orderRef").value("ORD-1"))
                .andRespond(withSuccess(
                        "{\"reservationId\":\"r-1\",\"sku\":\"SKU-1\",\"quantity\":2,"
                                + "\"orderRef\":\"ORD-1\",\"status\":\"RESERVED\"}",
                        MediaType.APPLICATION_JSON));

        ReservationInfo info = client.reserve("SKU-1", 2, "ORD-1");

        assertThat(info.reservationId()).isEqualTo("r-1");
        server.verify();
    }

    @Test
    void conflictMeansSoldOut() {
        server.expect(requestTo(BASE + "/api/inventory/reservations"))
                .andRespond(withStatus(HttpStatus.CONFLICT));

        assertThatThrownBy(() -> client.reserve("SKU-1", 1, "ORD-1"))
                .isInstanceOf(OutOfStockException.class);
    }

    @Test
    void serverErrorOnReserveIsReportedAsDownstreamFailure() {
        server.expect(requestTo(BASE + "/api/inventory/reservations"))
                .andRespond(withStatus(HttpStatus.INTERNAL_SERVER_ERROR));

        assertThatThrownBy(() -> client.reserve("SKU-1", 1, "ORD-1"))
                .isInstanceOf(DownstreamServiceException.class)
                .hasMessageContaining("inventory-service");
    }

    @Test
    void confirmAndReleaseCallTheirOwnEndpoints() {
        server.expect(requestTo(BASE + "/api/inventory/reservations/r-1/confirm"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess());
        server.expect(requestTo(BASE + "/api/inventory/reservations/r-2/release"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess());

        client.confirm("r-1");
        client.release("r-2");

        server.verify();
    }

    @Test
    void failedConfirmIsReportedAsDownstreamFailure() {
        server.expect(requestTo(BASE + "/api/inventory/reservations/r-1/confirm"))
                .andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE));

        assertThatThrownBy(() -> client.confirm("r-1"))
                .isInstanceOf(DownstreamServiceException.class);
    }
}
