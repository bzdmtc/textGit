package com.example.smart_learning.security;

import java.net.Inet4Address;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.URI;
import java.net.UnknownHostException;

/**
 * 校验用户可控的 URL，防止 SSRF（服务端请求伪造）：
 * 只允许 http/https，禁止 userInfo，解析 DNS 后拒绝回环、内网、链路本地、多播与保留地址。
 * 注意：校验时解析的 IP 与真正连接时的 IP 可能因 DNS rebinding 不同，高安全场景应使用解析结果直接建连。
 */
public final class UrlSafety {

    private UrlSafety() {
    }

    public static void assertPublicHttp(String rawUrl) {
        URI uri;
        try {
            uri = URI.create(rawUrl);
        } catch (Exception ex) {
            throw new IllegalArgumentException("URL 格式不正确");
        }
        String scheme = uri.getScheme();
        if (!"http".equalsIgnoreCase(scheme) && !"https".equalsIgnoreCase(scheme)) {
            throw new IllegalArgumentException("只允许 http/https 协议");
        }
        if (uri.getUserInfo() != null || uri.getHost() == null) {
            throw new IllegalArgumentException("URL 不允许包含用户信息");
        }
        InetAddress[] addresses;
        try {
            addresses = InetAddress.getAllByName(uri.getHost());
        } catch (UnknownHostException ex) {
            throw new IllegalArgumentException("域名无法解析");
        }
        for (InetAddress address : addresses) {
            if (isBlocked(address)) {
                throw new IllegalArgumentException("不允许访问内网或保留地址");
            }
        }
    }

    /** 判断一个解析后的 IP 是否属于不应由服务端主动访问的地址段 */
    static boolean isBlocked(InetAddress address) {
        if (address.isAnyLocalAddress() || address.isLoopbackAddress()
                || address.isLinkLocalAddress() || address.isSiteLocalAddress()
                || address.isMulticastAddress()) {
            return true;
        }
        byte[] bytes = address.getAddress();
        if (address instanceof Inet4Address) {
            int b0 = bytes[0] & 0xFF;
            int b1 = bytes[1] & 0xFF;
            if (b0 == 0) {
                return true;                                                // 0.0.0.0/8
            }
            if (b0 == 100 && b1 >= 64 && b1 <= 127) {
                return true;                                                // 100.64.0.0/10 (CGNAT)
            }
            if (b0 == 192 && b1 == 0 && (bytes[2] & 0xFF) == 0) {
                return true;                                                // 192.0.0.0/24
            }
            if (b0 == 198 && (b1 == 18 || b1 == 19)) {
                return true;                                                // 198.18.0.0/15
            }
            return b0 >= 240;                                               // 240.0.0.0/4 + 广播地址
        }
        if (address instanceof Inet6Address) {
            int b0 = bytes[0] & 0xFF;
            return (b0 & 0xFE) == 0xFC;                                     // fc00::/7 唯一本地地址 (ULA)
        }
        return false;
    }
}
