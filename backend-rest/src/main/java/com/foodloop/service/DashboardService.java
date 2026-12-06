package com.foodloop.service;

import com.foodloop.dao.AuxDao;
import com.foodloop.db.Database;
import com.foodloop.model.Models.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class DashboardService {
    private final AuxDao aux = new AuxDao();

    public Map<String, Object> summary(User user) {
        return Database.read(c -> {
            long[] offerStats = aux.offerStats(c, user.role(), user.id());
            Map<String, long[]> byStatus = aux.requestStats(c, user.role(), user.id());
            long total = 0, completed = 0, qtyRedistributed = 0;
            Map<String, Long> counts = new LinkedHashMap<>();
            for (var e : byStatus.entrySet()) {
                counts.put(e.getKey(), e.getValue()[0]);
                total += e.getValue()[0];
                if (e.getKey().equals("COMPLETED")) { completed = e.getValue()[0]; qtyRedistributed = e.getValue()[1]; }
            }
            Map<String, Object> out = new LinkedHashMap<>();
            out.put("totalOffers", offerStats[0]);
            out.put("availableOffers", offerStats[1]);
            out.put("totalRequests", total);
            out.put("requestsByStatus", counts);
            out.put("completedDonations", completed);
            out.put("quantityRedistributed", qtyRedistributed);
            out.put("completionRate", total == 0 ? 0.0 : Math.round(1000.0 * completed / total) / 10.0);
            return out;
        });
    }

    public List<Notification> notifications(User user) {
        return Database.read(c -> aux.notifications(c, user.id()));
    }

    public void markRead(User user, int id) {
        Database.read(c -> {
            if (aux.markRead(c, id, user.id()) == 0) throw new com.foodloop.db.ApiException(404, "Notification introuvable.");
            return null;
        });
    }

    public List<Category> categories() {
        return Database.read(aux::categories);
    }
}
