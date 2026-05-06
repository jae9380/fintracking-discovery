# fintracking-discovery

> Eureka 서비스 레지스트리 — 서비스 등록 · 탐색 · 헬스체크

---

## 사용 기술

| 분류      | 기술                               |
| --------- | ---------------------------------- |
| Discovery | Spring Cloud Netflix Eureka Server |

---

## 왜 서비스 레지스트리가 필요한가?

### 문제: MSA에서는 서비스 주소가 고정되지 않음

```
전통적인 방식 (모놀리식):
  http://192.168.1.10:8080/api/accounts  ← IP와 포트가 고정됨

MSA 환경:
  account-service 인스턴스 1: 192.168.1.11:38291 (랜덤 포트)
  account-service 인스턴스 2: 192.168.1.12:49183 (랜덤 포트)
  account-service 인스턴스 3: 192.168.1.13:51024 (랜덤 포트)
  → 어디로 요청해야 할지 알 수 없음
```

### 해결: Eureka가 주소를 관리

```
[account-service 시작]
    │  마이크로 서비스 구동, 포트는 38291(랜덤 포트)
    │  서비스명: FINTRACKING-ACCOUNT
    ▼
[Eureka Server]
    레지스트리에 등록
    ┌──────────────────────────────────────────────┐
    │ FINTRACKING-AUTH        → 192.168.1.10:41234 │
    │ FINTRACKING-ACCOUNT     → 192.168.1.11:38291 │
    │ FINTRACKING-TRANSACTION → 192.168.1.12:49183 │
    └──────────────────────────────────────────────┘
         │
         │  Gateway: account-service 주소 정보 필요
         │  Eureka: account-service 정보 안내
         ▼
    [Gateway → account-service로 라우팅]
```

---

## 동작 방식

### 서비스 등록 (각 서비스 → Eureka)

각 마이크로서비스의 설정:

```yaml
# application.yml (각 서비스)
eureka:
  client:
    service-url:
      defaultZone: http://localhost:8761/eureka
  instance:
    instance-id: ${spring.application.name}:${server.port}
    prefer-ip-address: true # 호스트명 대신 IP 사용
```

### 헬스체크 (Eureka ↔ 서비스)

Eureka는 등록된 서비스에 주기적으로 **heartbeat**를 확인합니다.
일정 시간 응답이 없으면 레지스트리에서 자동으로 제거합니다.

```
[Eureka]  ←── heartbeat 30초마다 ──► [account-service]
           응답 없으면 90초 후 제거
```

### 로드밸런싱 (Gateway)

같은 서비스가 여러 인스턴스로 실행 중일 때, Gateway가 자동으로 분산합니다.

```
요청 1 → lb://FINTRACKING-ACCOUNT → 인스턴스 1
요청 2 → lb://FINTRACKING-ACCOUNT → 인스턴스 2 (라운드로빈)
요청 3 → lb://FINTRACKING-ACCOUNT → 인스턴스 3
```

---

## 구성

```java
// FintrackingDiscoveryApplication.java
@SpringBootApplication
@EnableEurekaServer  // 이 어노테이션 하나로 Eureka 서버 활성화
public class FintrackingDiscoveryApplication {
    public static void main(String[] args) {
        SpringApplication.run(FintrackingDiscoveryApplication.class, args);
    }
}
```

```yaml
# application.yml
server:
  port: 8761

spring:
  application:
    name: fintracking-discovery

eureka:
  client:
    register-with-eureka: false # 자기 자신은 등록 안 함
    fetch-registry: false # 자기 자신의 레지스트리는 조회 안 함
  server:
    enable-self-preservation: false # 개발 환경에서 자기보존 모드 비활성화
```

---

## Eureka 대시보드

서버가 실행되면 `http://localhost:8761`에서 웹 대시보드를 확인할 수 있습니다.
현재 등록된 서비스 목록, 상태, 인스턴스 수를 시각적으로 볼 수 있습니다.

```
Eureka Dashboard (http://localhost:8761)
┌──────────────────────────────────────────────────┐
│ Instances currently registered with Eureka       │
├──────────────────┬───────────┬───────────────────┤
│ Application      │ AMIs      │ Availability Zones│
├──────────────────┼───────────┼───────────────────┤
│ FINTRACKING-1    │ n/a (1)   │ (1)               │
│ FINTRACKING-2    │ n/a (1)   │ (1)               │
│ FINTRACKING-3    │ n/a (1)   │ (1)               │
│ ...              │           │                   │
└──────────────────┴───────────┴───────────────────┘
```

---

## 서비스 시작 순서

Discovery 서버는 **가장 먼저 실행**해야 합니다.
다른 서비스들이 시작 시 Eureka에 등록하려고 하기 때문입니다.

```
실행 순서:
1. fintracking-discovery  (포트 8761) ← 먼저 실행
2. fintracking-config     (포트 8888)
3. fintracking-gateway    (포트 8000)
4. 나머지 서비스들        (랜덤 포트)
```
