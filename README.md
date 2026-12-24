# ShopLite Gatling course project

The load-test project for the Gatling full course. It starts as a copy of
Gatling's official Java Maven demo
(`gatling/gatling-maven-plugin-demo-java`, commit `86b2a92`) and grows one
lecture at a time. Every simulation targets ShopLite, the course's own demo
app, on `http://localhost:8080`.

- Gatling 3.17.0, Java SDK
- gatling-maven-plugin 4.23.0
- Maven 3.10.2 through the wrapper (`./mvnw`), no Maven install needed
- Any JDK from 11 to 25

## Check your setup

```bash
./mvnw -v
```

Read the `Java version` line: it must be 11 or newer.

## Run a simulation

Get ShopLite from https://github.com/ersanilbagzai/shoplite and start it first:

```bash
git clone https://github.com/ersanilbagzai/shoplite.git
cd shoplite
./mvnw spring-boot:run
```

Then, in another terminal, check that it is really ShopLite on port 8080:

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

Lectures with a hands-on demo have a start and an end tag, named after the
lecture: `v3-07-03-start` is the code at the start of lecture 7.3, and
`v3-07-03-end` is the finished code. Start your own branch from the lecture
you are on:

```bash
git tag -l 'v3-*'
git switch -c my-07-03 v3-07-03-start
```

The bonus lectures have branches of their own: `v3-appendix` (Java for
testers), `v3-appendix-kotlin` and `v3-appendix-js`.

The tags that start with `s` (`s02-03-start`, for example) belong to the
earlier version of this course and use Gatling 3.16.1.
