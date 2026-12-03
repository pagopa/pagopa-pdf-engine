package it.gov.pagopa.pdf.engine.client.impl;

import org.apache.http.HttpClientConnection;
import org.apache.http.conn.ConnectionPoolTimeoutException;
import org.apache.http.conn.ConnectionRequest;
import org.apache.http.conn.routing.HttpRoute;
import org.apache.http.impl.conn.PoolingHttpClientConnectionManager;
import org.apache.http.pool.PoolStats;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.function.BiConsumer;

final class MeasuredConnectionPool extends PoolingHttpClientConnectionManager {
	private final BiConsumer<Map<String, String>, Map<String, Double>> track;
	private final ThreadLocal<String> requestId = new ThreadLocal<>();
	private final Map<HttpClientConnection, Lease> leases = new ConcurrentHashMap<>();

	MeasuredConnectionPool(long ttlMs, BiConsumer<Map<String, String>, Map<String, Double>> track) {
		super(ttlMs, TimeUnit.MILLISECONDS);
		this.track = track;
	}

	void startRequest(String id) {
		requestId.set(id);
	}

	void endRequest() {
		requestId.remove();
	}

	@Override
	public ConnectionRequest requestConnection(HttpRoute route, Object state) {
		ConnectionRequest delegate = super.requestConnection(route, state);
		String id = requestId.get();
		if (id == null) {
			return delegate;
		}

		return new ConnectionRequest() {
			@Override
			public boolean cancel() {
				return delegate.cancel();
			}

			@Override
			public HttpClientConnection get(long timeout, TimeUnit unit)
					throws InterruptedException, ExecutionException, ConnectionPoolTimeoutException {
				PoolStats before = getStats(route);
				long start = System.nanoTime();
				try {
					HttpClientConnection connection = delegate.get(timeout, unit);
					long acquired = System.nanoTime();
					// Cancellation can release the connection from the deadline thread.
					leases.put(connection, new Lease(id, route, before, start, acquired));
					return connection;
				} catch (ConnectionPoolTimeoutException | InterruptedException | ExecutionException e) {
					long elapsed = System.nanoTime() - start;
					String outcome;
					if (e instanceof ConnectionPoolTimeoutException) {
						outcome = "pool_timeout";
					} else if (e instanceof InterruptedException) {
						outcome = "interrupted";
					} else {
						outcome = "lease_error";
					}
					emit(id, route, before, outcome, elapsed, null);
					throw e;
				}
			}
		};
	}

	@Override
	public void releaseConnection(HttpClientConnection connection, Object state, long keepalive, TimeUnit unit) {
		Lease lease = leases.remove(connection);
		super.releaseConnection(connection, state, keepalive, unit);
		if (lease != null) {
			emit(lease.requestId(), lease.route(), lease.before(), "acquired",
					lease.acquired() - lease.start(), System.nanoTime() - lease.acquired());
		}
	}

	private void emit(String id, HttpRoute route, PoolStats before, String outcome, long waitNs, Long holdNs) {
		try {
			PoolStats after = getStats(route);
			PoolStats total = getTotalStats();
			Map<String, Double> metrics = new HashMap<>(Map.of(
					"pool_wait_ms", waitNs / 1e6,
					"route_leased_before", (double) before.getLeased(),
					"route_pending_before", (double) before.getPending(),
					"route_leased_after", (double) after.getLeased(),
					"route_pending_after", (double) after.getPending(),
					"route_max", (double) after.getMax(),
					"pool_leased_after", (double) total.getLeased(),
					"pool_pending_after", (double) total.getPending(),
					"pool_max", (double) total.getMax()));
			if (holdNs != null) {
				metrics.put("connection_held_ms", holdNs / 1e6);
			}
			track.accept(Map.of("title", "PDF_ENGINE_JAVA_HTTP_POOL", "reqId", id,
					"route", route.toString(), "outcome", outcome), metrics);
		} catch (RuntimeException e) {
			LoggerFactory.getLogger(MeasuredConnectionPool.class).warn("Failed to publish HTTP pool telemetry", e);
		}
	}

	private record Lease(String requestId, HttpRoute route, PoolStats before, long start, long acquired) {
	}
}
