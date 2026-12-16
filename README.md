# ShopLite Gatling course project

The load-test project for the Gatling full course. It starts as a copy of
Gatling's official Java Maven demo
(`gatling/gatling-maven-plugin-demo-java`, commit `86b2a92`) and grows one
lecture at a time. Every simulation targets ShopLite, the course's own demo
app, on `http://localhost:8080`.

- Gatling 3.16.1, Java SDK
- gatling-maven-plugin 4.22.3
- Maven 3.10.2 through the wrapper (`./mvnw`), no Maven install needed
- Any JDK from 11 to 25

## Check your setup

```bash
./mvnw -v
```

Read the `Java version` line: it must be 11 or newer.

## Run a simulation

Get ShopLite from https://github.com/ersanilbagzai/shoplite and start it first
(lecture 0.4):

```bash
git clone https://github.com/ersanilbagzai/shoplite.git
cd shoplite
./mvnw spring-boot:run
```

Then, in another terminal, check that it is really ShopLite
on port 8080:

```bash
curl -s localhost:8080/actuator/health
```

Run one simulation by name:

```bash
./mvnw gatling:test -Dgatling.simulationClass=shoplite.FirstSimulation
```

Without `-Dgatling.simulationClass`, the plugin asks you to pick a
simulation when there is more than one. In CI (`-B` or `CI=true`) it fails
instead. Reports go to `target/gatling/<simulation>-<timestamp>/index.html`.

## Checkpoints

Each lecture has a start and an end tag. Start your own branch from the
lecture you are on:

```bash
git switch -c my-s02-03 s02-03-start
```

| Tag | State |
|---|---|
| `s02-02-start` | The official demo, unchanged |
| `s02-02-end`, `s02-03-start` | Renamed to `io.shoplite:shoplite-gatling-course`; `example/`, `.gatling/` and `.github/` removed; no simulation yet |
| `s02-03-end` … `s02-07-start` | `shoplite.FirstSimulation` (one GET, one user) |
| `s02-07-end`, `s02-end` | Adds `shoplite.ThreeEndpointsSimulation` (the 2.7 exercise solution) |
