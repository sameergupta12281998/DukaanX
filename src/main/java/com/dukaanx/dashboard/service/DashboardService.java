package com.dukaanx.dashboard.service;

import com.dukaanx.dashboard.dto.DashboardResponse;

import java.util.UUID;

public interface DashboardService {

    DashboardResponse getDashboard(UUID shopId);
}
