# Access Control Backend

The application starts with educational demo data by default so a clean Docker database is
immediately usable by the UI:

- `viewer@example.org` / `Viewer123!`
- `operator@example.org` / `Operator123!`

Both demo users must change their password after the first login. Disable this initializer in
non-demo environments with `DEMO_DATA_ENABLED=false`; the two passwords can be overridden with
`DEMO_VIEWER_PASSWORD` and `DEMO_OPERATOR_PASSWORD`.

The administrator is not a demo account. It is created only from
`BOOTSTRAP_ADMIN_EMAIL`, `BOOTSTRAP_ADMIN_NAME`, and `BOOTSTRAP_ADMIN_PASSWORD`.

Run tests with:

```shell
mvn test
```

## Frontend

The React UI is in `frontend`. During development, start the backend on port 8080 and run:

```shell
cd frontend
npm install
npm run dev
```

Vite proxies `/api` to the backend. For a local production build, compile and copy the UI into
Spring Boot static resources before packaging:

```shell
cd frontend
npm install
npm run build:backend
cd ..
mvn package
```

`frontend/node_modules`, `frontend/dist`, and generated `src/main/resources/static` files are not
committed. The Dockerfile performs the same sequence in isolated Node and Maven stages, so
`docker build .` produces a single runnable jar/image containing the UI.
