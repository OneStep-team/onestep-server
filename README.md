# onestep-server

한걸음 백엔드 서버 (Spring Boot 4, Java 21, MySQL 8)

## 준비물

- JDK 21
- Docker Desktop
- GitHub `OneStep-team` 조직 계정 (설정 저장소가 비공개라 권한 필요)

## 실행 방법

### 1. 클론

DB 비밀번호 같은 설정은 비공개 저장소 `onestep-config`에 있고, `config` 폴더에 서브모듈로 연결되어 있습니다.

```bash
git clone --recurse-submodules https://github.com/OneStep-team/onestep-server.git
cd onestep-server
```

이미 클론했는데 `config` 폴더가 비어 있다면 아래 명령만 실행하면 됩니다.

```bash
git submodule update --init
```

`config/application-local.yaml` 파일이 보이면 정상입니다. 파일을 직접 만들 필요는 없습니다.

### 2. DB 실행

Docker Desktop을 켠 뒤 실행합니다.

```bash
docker compose -f docker/docker-compose.local.yaml up -d
```

테이블과 기본 데이터는 서버가 켜질 때 자동으로 만들어집니다.

### 3. 서버 실행

IntelliJ에서는 `onestep-server` 폴더를 열고 `OneStepApplication`을 실행합니다. DB 연결 오류가 나면 실행 설정의 환경변수에 `SPRING_PROFILES_ACTIVE=local`을 넣습니다. 터미널에서는 아래 명령을 사용합니다.

```bash
# Windows
.\gradlew.bat bootRun

# Mac
./gradlew bootRun
```

### 4. 확인

- Swagger: http://localhost:8080/swagger-ui.html
- 테스트 계정: `test@onestep.com` / `test1234`, PIN `1234`

게임 기능까지 쓰려면 AI 서버(`onestep-ai`, 8081 포트)도 켜야 합니다.

## 최신 코드 받기

```bash
git pull
git submodule update --init
```

## 자주 나는 오류

| 증상 | 해결 |
|---|---|
| `config` 폴더가 비어 있음 | `git submodule update --init` |
| 클론 중 `onestep-config`에서 `Repository not found` | 조직에 속한 GitHub 계정으로 로그인했는지 확인 |
| `Failed to configure a DataSource` | IDE에서 직접 실행했다면 환경변수 `SPRING_PROFILES_ACTIVE=local`을 넣었는지, `config/application-local.yaml`이 있는지, `onestep-server` 폴더를 열었는지 확인 |
| `Communications link failure` | Docker Desktop과 DB 컨테이너가 켜져 있는지 확인 (3307 포트) |
