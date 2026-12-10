package com.denys.cupoliquidacion.identity_service.application.usecase;

import com.denys.cupoliquidacion.identity_service.application.port.input.AggregateAuditUseCase;
import com.denys.cupoliquidacion.identity_service.application.port.output.AuditQueryPort;
import com.denys.cupoliquidacion.identity_service.application.port.output.RemoteAuditPort;
import com.denys.cupoliquidacion.identity_service.domain.model.AuditFilter;
import com.denys.cupoliquidacion.identity_service.domain.model.AuditRecord;
import org.springframework.stereotype.Service;

import java.time.OffsetDateTime;
import java.util.*;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

@Service
public class AggregateAuditService implements AggregateAuditUseCase {
    private final RemoteAuditPort remote;
    private final AuditQueryPort local;

    public AggregateAuditService(RemoteAuditPort remote, AuditQueryPort local) {
        this.remote = remote; this.local = local;
    }

    @Override
    public Result aggregate(AuditFilter f, Map<String, String> params, int page, int size, String auth) {
        int window = (page + 1) * size;                       // cada fuente aporta sus primeras `window`
        Map<String, String> p = new LinkedHashMap<>(params);
        p.put("page", "0"); p.put("size", String.valueOf(window));

        Map<String, String> status = new TreeMap<>();
        List<Map<String, Object>> all = new ArrayList<>();
        long total = 0;

        try (var ex = Executors.newVirtualThreadPerTaskExecutor()) {
            var futures = new LinkedHashMap<String, Future<RemoteAuditPort.Remote>>();
            for (String s : remote.sources()) futures.put(s, ex.submit(() -> remote.fetch(s, p, auth)));
            var mine = local.find(f, 0, window);
            total += mine.total();
            mine.content().forEach(r -> all.add(toMap(r)));
            status.put("identity", "OK");
            for (var e : futures.entrySet()) {
                try {
                    var r = e.getValue().get(8, TimeUnit.SECONDS);
                    all.addAll(r.data()); total += r.total(); status.put(e.getKey(), "OK");
                } catch (Exception ex2) { status.put(e.getKey(), "UNAVAILABLE"); }
            }
        }
        all.sort(Comparator.comparing((Map<String, Object> m) ->
            OffsetDateTime.parse(String.valueOf(m.get("occurredAt")))).reversed());
        int from = Math.min(page * size, all.size());
        int to = Math.min(from + size, all.size());
        return new Result(new ArrayList<Object>(all.subList(from, to)), total, status);
    }

    private static Map<String, Object> toMap(AuditRecord r) {
        var m = new LinkedHashMap<String, Object>();
        m.put("auditId", r.auditId()); m.put("correlationId", r.correlationId());
        m.put("actorId", r.actorId()); m.put("actorType", r.actorType()); m.put("username", r.username());
        m.put("roleSnapshot", r.roleSnapshot()); m.put("serviceName", r.serviceName());
        m.put("action", r.action()); m.put("entityType", r.entityType()); m.put("entityId", r.entityId());
        m.put("beforeState", r.beforeState()); m.put("afterState", r.afterState());
        m.put("reason", r.reason()); m.put("result", r.result());
        m.put("occurredAt", r.occurredAt().toString()); m.put("source", r.source());
        return m;
    }
}
