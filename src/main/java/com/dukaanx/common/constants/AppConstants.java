package com.dukaanx.common.constants;

public final class AppConstants {

    private AppConstants() {}

    public static final String API_VERSION = "/v1";
    public static final String AUTH_API = API_VERSION + "/auth";
    public static final String SHOP_API = API_VERSION + "/shop";
    public static final String ADMIN_API = API_VERSION + "/admin";
    public static final String SUBSCRIPTION_API = API_VERSION + "/subscription";
    public static final String BILLING_API = API_VERSION + "/billing";
    public static final String INVENTORY_API = API_VERSION + "/inventory";
    public static final String CUSTOMER_API = API_VERSION + "/customers";
    public static final String PURCHASE_API = API_VERSION + "/purchase";
    public static final String EXPENSE_API = API_VERSION + "/expenses";
    public static final String DASHBOARD_API = API_VERSION + "/dashboard";
    public static final String REPORTS_API = API_VERSION + "/reports";
    public static final String PAYMENT_API = API_VERSION + "/payments";
    public static final String NOTIFICATION_API = API_VERSION + "/notifications";

    public static final int DEFAULT_PAGE_NUMBER = 0;
    public static final int DEFAULT_PAGE_SIZE = 20;
    public static final int MAX_PAGE_SIZE = 100;

    public static final String DEFAULT_SORT_BY = "createdAt";
    public static final String DEFAULT_SORT_DIR = "desc";

    public static final String BEARER_PREFIX = "Bearer ";
    public static final String AUTHORIZATION_HEADER = "Authorization";
    public static final String DEVICE_ID_HEADER = "X-Device-Id";
    public static final String REQUEST_ID_HEADER = "X-Request-Id";

    public static final String INDIA_CURRENCY = "INR";
    public static final String INDIA_TIMEZONE = "Asia/Kolkata";

    public static final String OTP_CACHE_PREFIX = "otp:";
    public static final String REFRESH_TOKEN_CACHE_PREFIX = "refresh:";
    public static final String BLACKLISTED_TOKEN_CACHE_PREFIX = "blacklist:";
    public static final String RATE_LIMIT_CACHE_PREFIX = "ratelimit:";
    public static final String TRUSTED_DEVICE_CACHE_PREFIX = "device:";
    public static final String PENDING_REGISTRATION_PREFIX = "pending_register:";
}
