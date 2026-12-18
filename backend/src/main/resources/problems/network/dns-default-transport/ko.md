---
title: DNS 질의의 기본 전송 방식
choices:
  a: "TCP 80"
  b: "TCP 443"
  c: "UDP 53"
  d: "UDP 123"
---
클라이언트가 `example.com`의 IP 주소를 알아내기 위해 DNS 서버에 일반적인 질의를 보낼 때, 기본으로 사용하는 전송 계층 프로토콜과 포트는?

<!-- explanation -->
일반적인 DNS 질의는 **UDP 53번 포트**를 사용한다. 질의와 응답이 짧아서 연결 수립 과정이 없는 UDP가 빠르고 효율적이기 때문이다.

단, 응답이 너무 커서 잘린 경우(응답에 TC 플래그가 설정됨)나 DNS 서버 간 존 전송(AXFR)에는 **TCP 53번**을 사용한다.

- TCP 80: HTTP
- TCP 443: HTTPS
- UDP 123: NTP(시간 동기화)
