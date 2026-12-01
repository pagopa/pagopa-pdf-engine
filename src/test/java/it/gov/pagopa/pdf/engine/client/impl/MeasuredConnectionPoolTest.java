package it.gov.pagopa.pdf.engine.client.impl;

import org.apache.http.HttpClientConnection;
import org.apache.http.HttpHost;
import org.apache.http.conn.ConnectionPoolTimeoutException;
import org.apache.http.conn.routing.HttpRoute;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MeasuredConnectionPoolTest {
	@Test
	void reportsTimeoutAndCorrelatesReleaseOnAnotherThread() throws Exception {
		List<PoolEvent> events = new ArrayList<>();
		try (MeasuredConnectionPool pool = new MeasuredConnectionPool(60_000,
				(properties, measurements) -> events.add(new PoolEvent(properties, measurements)))) {
			pool.setMaxTotal(1);
			HttpRoute route = new HttpRoute(new HttpHost("localhost", 3000));

			pool.startRequest("first");
			HttpClientConnection connection = pool.requestConnection(route, null).get(1, TimeUnit.SECONDS);
			pool.endRequest();

			pool.startRequest("second");
			assertThrows(ConnectionPoolTimeoutException.class,
					() -> pool.requestConnection(route, null).get(25, TimeUnit.MILLISECONDS));
			pool.endRequest();

			assertEquals(1, events.size());
			PoolEvent timeout = events.get(0);
			assertEquals("second", timeout.properties().get("reqId"));
			assertEquals("pool_timeout", timeout.properties().get("outcome"));
			assertEquals(1.0, timeout.measurements().get("route_leased_before").doubleValue());
			assertTrue(timeout.measurements().get("pool_wait_ms") >= 20);
			assertFalse(timeout.measurements().containsKey("connection_held_ms"));

			CompletableFuture.runAsync(() -> pool.releaseConnection(connection, null, 0, TimeUnit.MILLISECONDS))
					.get(1, TimeUnit.SECONDS);
			PoolEvent released = events.get(1);
			assertEquals("first", released.properties().get("reqId"));
			assertEquals("acquired", released.properties().get("outcome"));
			assertTrue(released.measurements().get("connection_held_ms") >= 20);
			assertEquals(0.0, released.measurements().get("route_leased_after").doubleValue());

			HttpClientConnection untracked = pool.requestConnection(route, null).get(1, TimeUnit.SECONDS);
			pool.releaseConnection(untracked, null, 0, TimeUnit.MILLISECONDS);
			assertEquals(2, events.size());
		}
	}

	private record PoolEvent(Map<String, String> properties, Map<String, Double> measurements) {
	}
}
