# FlowFlix OTT Platform

FlowFlix is a full-stack OTT streaming application built with React, Spring Boot, MySQL, Docker, Jenkins, and Kubernetes.

Users can browse and search movies, register and sign in, manage favorites and watchlists, play videos, track watch history, write reviews, and purchase subscriptions. Administrators can manage movies, users, reviews, subscriptions, payments, banners, and platform analytics.

## Features

- JWT-based authentication and role-based access
- Movie browsing, search, genres, featured, latest, trending, and recommended content
- Optional LangChain4j personalized recommendations using the active movie catalog
- Video playback, trailers, watch progress, and watch history
- Favorites, watchlists, reviews, and ratings
- UPI-style mock payment and subscription workflows
- Admin dashboard and content management
- MySQL persistence and Spring Boot Actuator health endpoints
- Optional AWS S3 media storage with byte-range video streaming
- Docker Compose, Jenkins CI/CD, and Kubernetes deployment

## Project Status

FlowFlix is a complete full-stack academic project. Some repository structure and deployment cleanup is still required before it is production-ready:

- Fix hardcoded frontend API URLs
- Replace mock UPI payment handling with a real payment provider
- Replace local and ephemeral media storage with persistent or object storage
- Replace development secrets and committed Kubernetes Secret values

## Architecture

```text
React Browser
    |
    | HTTP / REST
    v
Spring Boot API :8081
    |                 |
    | JDBC            | Local uploads or AWS S3
    v                 v
MySQL 8             uploads/

Docker Compose or Kubernetes
    |-- frontend (Nginx)
    |-- backend (Spring Boot)
    `-- mysql
```

## Technology Stack

| Area | Technology |
|---|---|
| Frontend | React 18, React Router, Axios, Bootstrap, React Bootstrap |
| Backend | Spring Boot 2.7, Java 17, Spring Security, Spring Data JPA, LangChain4j (optional) |
| Database | MySQL 8 |
| Cloud storage | AWS S3 (optional) |
| Authentication | JWT |
| Containers | Docker and Docker Compose |
| CI/CD | Jenkins |
| Orchestration | Kubernetes |

## Repository Layout

```text
OTT-Platform/
├── src/main/java/com/cdac/flowflix/  # Spring Boot application source
├── src/main/resources/              # application.properties and SQL resources
├── src/test/java/                    # backend tests
├── frontend/                         # React application
├── backend/                          # Maven and backend container files
├── k8s/                              # Kubernetes deployments and secrets
├── docker-compose.yml                # local Docker Compose stack
├── Jenkinsfile                       # Jenkins CI/CD pipeline
├── uploads/                          # uploaded posters, banners, trailers, and videos
└── CONTRIBUTORS.md                   # project contributors
```

The Spring Java source is stored at the repository root in `src/`, while Maven metadata is in `backend/`. Maven is configured to compile the root source and test directories; run backend Maven commands with `backend/mvnw -f backend/pom.xml`.

## Prerequisites

- Java 17
- Maven
- Node.js 18 and npm
- MySQL 8
- Docker and Docker Compose
- Jenkins for CI/CD
- kubectl and access to a Kubernetes cluster

## Quick Start

```bash
git clone https://github.com/smile2112-hub/OTT-Platform.git
cd OTT-Platform
```

## Configuration

### Backend environment variables

| Variable | Default | Purpose |
|---|---|---|
| `SERVER_PORT` | `8081` | Backend HTTP port |
| `SPRING_DATASOURCE_URL` | `jdbc:mysql://localhost:3306/cinemaDB` | MySQL JDBC URL |
| `SPRING_DATASOURCE_USERNAME` | `root` | Database username |
| `SPRING_DATASOURCE_PASSWORD` | `root` | Database password |
| `SPRING_JPA_HBM2DDL` | `update` | Hibernate schema mode |
| `SPRING_JPA_SHOW_SQL` | `false` | Enable SQL logging |
| `JWT_SECRET` | Development fallback | Secret used to sign JWT tokens |
| `PAYMENT_UPI_ID` | Empty | Mock UPI payment identifier |
| `PAYMENT_UPI_NAME` | `FlowFlix` | Mock UPI account name |
| `STORAGE_PROVIDER` | `local` | Set to `s3` to store uploaded media in AWS S3 |
| `AWS_REGION` | `us-east-1` | AWS region containing the media bucket |
| `AWS_S3_BUCKET` | Empty | Required S3 bucket when `STORAGE_PROVIDER=s3` |
| `AI_RECOMMENDATIONS_ENABLED` | `false` | Enables the LangChain4j recommendations endpoint |
| `OPENAI_API_KEY` | Empty | Required when AI recommendations are enabled |
| `OPENAI_MODEL_NAME` | `gpt-4o-mini` | OpenAI chat model used by LangChain4j |

Never commit real database passwords, JWT secrets, payment credentials, Docker Hub tokens, or kubeconfig files.

### AWS S3 media storage

Set `STORAGE_PROVIDER=s3`, `AWS_REGION`, and `AWS_S3_BUCKET` to enable S3-backed posters, banners, trailers, and videos. Configure AWS credentials with the AWS SDK default credential chain (for example, an IAM role on EC2/ECS/EKS or local environment credentials); do not add access keys to application properties or commit them. The application's IAM identity needs `s3:PutObject`, `s3:GetObject`, and `s3:DeleteObject` for the bucket's media objects. Keep the bucket private: the backend serves media through the existing `/api/files/**` and `/api/video/stream/{id}` endpoints, including ranged video requests.

With S3 enabled, `POST /api/movie/createMovie` writes uploaded media to S3; the existing file and video endpoints read it back from S3.

Docker Compose passes the S3 settings and optional AWS environment credentials through to the backend container. Use an IAM role when available; for local testing, export credentials in the shell without storing them in the repository:

```bash
export STORAGE_PROVIDER=s3 AWS_REGION=us-east-1 AWS_S3_BUCKET=your-bucket
# Export AWS_ACCESS_KEY_ID, AWS_SECRET_ACCESS_KEY, and AWS_SESSION_TOKEN if needed.
docker compose up --build
```

For Kubernetes, create the optional storage ConfigMap (replace the region and bucket), then apply the backend service account and deployment:

```bash
kubectl create configmap flowflix-storage-config \
  --from-literal=storage-provider=s3 \
  --from-literal=aws-region=us-east-1 \
  --from-literal=aws-s3-bucket=your-bucket \
  --dry-run=client -o yaml | kubectl apply -f -
kubectl apply -f k8s/backend-service-account.yaml
kubectl apply -f k8s/backend-deployment.yaml
```

On EKS, associate the `flowflix-backend` service account with an IAM role that has the required S3 permissions (IRSA or EKS Pod Identity); do not put AWS access keys in the manifest. Without the ConfigMap, the application retains local storage.

### LangChain4j recommendations

Set `AI_RECOMMENDATIONS_ENABLED=true` and provide `OPENAI_API_KEY` to enable `POST /api/recommendation/ai`. The endpoint accepts a viewer preference and a result limit from 1 to 10:

```json
{
  "preference": "thoughtful science fiction with strong characters",
  "limit": 5
}
```

The model receives the viewer preference and metadata for up to 50 active movies, selects catalog IDs, and the API filters its output against those IDs before returning recommendation DTOs. The AI integration is disabled by default, sends that request data to OpenAI when enabled, and requires a valid user JWT under the existing security rules. Do not include sensitive personal information in preferences.

### Frontend API configuration

The active React application is under `frontend/src`. Several API clients currently use `http://127.0.0.1:8081/api` or `http://127.0.0.1:8081`. For container or Kubernetes deployment, configure the frontend API origin consistently and route `/api/` through Nginx or the cluster ingress.

## Local Development

### MySQL

Start MySQL on your host or as a container:

```bash
docker run --name flowflix-mysql \
  -e MYSQL_ROOT_PASSWORD=root \
  -e MYSQL_DATABASE=cinemaDB \
  -p 3307:3306 \
  -d mysql:8.0
```

### Backend

Start the backend from the repository root:

```bash
bash backend/mvnw -f backend/pom.xml spring-boot:run
```

The backend listens on `http://localhost:8081` by default.

Health endpoints include:

- `http://localhost:8081/health`
- `http://localhost:8081/actuator/health`

### Frontend

```bash
cd frontend
npm ci
npm start
```

The frontend development server normally runs on `http://localhost:3000`.

### Docker Compose

```bash
docker compose up --build
```

Services and ports:

| Service | URL or port |
|---|---|
| Frontend | `http://localhost:3000` |
| Backend | `http://localhost:8081` |
| MySQL | Host port `3307` |

Docker Compose mounts a named volume for uploaded media at `/app/uploads`.

## Application Routes

### Public user routes

| Route | Purpose |
|---|---|
| `/` and `/home` | Home page |
| `/login` | Sign in |
| `/register` | Account registration |
| `/movies` and `/search` | Search and browse movies |
| `/movie/:id` | Movie details |

### Protected user routes

| Route | Purpose |
|---|---|
| `/watch/:id` | Video playback |
| `/profile` | User profile |
| `/favorite` and `/favorites` | Favorite movies |
| `/watchlist` and `/my-watchlist` | Watchlist |
| `/subscription` | Subscription plans |
| `/payment` | Payment flow |
| `/my-reviews` | User reviews |

### Admin routes

| Route | Purpose |
|---|---|
| `/admin` | Admin dashboard |
| `/admin/movies` | Manage movies |
| `/admin/add-movie` | Add a movie |
| `/admin/edit-movie/:id` | Edit a movie |
| `/admin/users` | Manage users |
| `/admin/reviews` | Manage reviews |
| `/admin/subscriptions` | Manage subscriptions |

## Backend API Overview

The backend exposes REST APIs under `/api`, with health endpoints outside `/api`.

| Resource | Example endpoints |
|---|---|
| Authentication | `POST /api/login`, `POST /api/auth/login`, `POST /api/logout` |
| Users | `POST /api/user/register`, `GET /api/user/profile`, `PUT /api/user/changePassword` |
| Movies | `GET /api/movie/getAllMovies`, `GET /api/movie/{id}`, `POST /api/movie` |
| Discovery | `GET /api/movie/featured`, `GET /api/movie/latest`, `GET /api/movie/trending` |
| Search | `GET /api/movie/search/{keyword}`, `GET /api/home/search/{keyword}` |
| Recommendations | `GET /api/recommendation/trending`, `GET /api/recommendation/genre/{genre}`, `POST /api/recommendation/ai` (optional) |
| Favorites | `POST /api/favorite/add`, `GET /api/favorite/my`, `GET /api/favorite/check/{movieId}` |
| Watchlist | `POST /api/watchlist/add`, `GET /api/watchlist/my`, `DELETE /api/watchlist/remove/{movieId}` |
| Watch history | `POST /api/history/save`, `GET /api/history/continue`, `GET /api/history/my` |
| Reviews | `POST /api/review`, `GET /api/review/movie/{movieId}`, `PUT /api/review/{id}` |
| Subscriptions | `POST /api/subscription/purchase`, `GET /api/subscription/current`, `GET /api/subscription/active` |
| Payments | `POST /api/payment/create`, `POST /api/payment/verify`, `GET /api/payment/my` |
| Media | `GET /api/files/poster/{filename}`, `GET /api/video/stream/{id}` |
| Admin | Dashboard, user, movie, review, subscription, and revenue endpoints under `/api/admin` |

Controller mappings are defined under `src/main/java/com/cdac/flowflix/controller/`. The final set of enabled endpoints should be verified against the running Spring application because several endpoint variants and legacy mappings exist.

## Testing

Frontend tests:

```bash
cd frontend
CI=true npm test -- --watchAll=false --passWithNoTests
npm run build
```

Backend tests:

```bash
cd backend
mvn test
```

Jenkins publishes backend Surefire XML reports from `backend/target/surefire-reports/*.xml`.

## Jenkins CI/CD

The `Jenkinsfile` defines the following pipeline:

1. Check out the repository.
2. Run backend Maven tests.
3. Run frontend tests and build the React application.
4. Build backend and frontend Docker images.
5. Push build-number tags and `latest` tags to Docker Hub.
6. On `main`, apply Kubernetes manifests and wait for rollouts to complete.

Configure these Jenkins credentials:

| Credential ID | Jenkins type | Purpose |
|---|---|---|
| `dockerhub-credentials` | Username with password | Docker Hub authentication |
| `kubeconfig-credentials` | Secret file | Kubernetes cluster authentication |

The Jenkins agent must have Git, Java 17, Maven, Node.js 18, npm, Docker, and kubectl.

Create a Pipeline job with **Pipeline script from SCM**, set the script path to `Jenkinsfile`, and configure a GitHub webhook or polling trigger.

## Kubernetes Deployment

The `k8s/` directory contains:

- `mysql-deployment.yaml`
- `backend-deployment.yaml`
- `frontend-deployment.yaml`
- `secrets.yaml`

Replace example secrets and Docker Hub image names before deployment.

```bash
kubectl apply -f k8s/secrets.yaml
kubectl apply -f k8s/mysql-deployment.yaml
kubectl wait --for=condition=ready pod -l app=mysql --timeout=120s
kubectl apply -f k8s/backend-service-account.yaml
kubectl apply -f k8s/backend-deployment.yaml
kubectl apply -f k8s/frontend-deployment.yaml
```

Check resources:

```bash
kubectl get pods
kubectl get services
kubectl rollout status deployment/flowflix-backend
kubectl rollout status deployment/flowflix-frontend
```

Update an image manually:

```bash
kubectl set image deployment/flowflix-backend \
  backend=DOCKERHUB_USER/flowflix-backend:TAG

kubectl set image deployment/flowflix-frontend \
  frontend=DOCKERHUB_USER/flowflix-frontend:TAG
```

For a local cluster:

```bash
minikube start
minikube service flowflix-frontend-service
```

## Security and Deployment Notes

- Replace development database and JWT secrets before deployment.
- Kubernetes Secret values in `k8s/secrets.yaml` are base64 encoded; do not treat them as encrypted.
- Prefer Jenkins credentials, Kubernetes Secrets, or an external secret manager for production.
- Replace or remove the fixed default administrator setup before exposing the application.
- Restrict CORS origins to deployed frontend domains.
- The current Kubernetes media volume is an `emptyDir`; uploaded files are not persistent across rescheduling or pod replacement.
- Local media storage remains the default; configure private AWS S3 storage for durable, multi-instance uploads.
- The payment flow is a mock UPI workflow, not a live payment gateway integration.

## Known Repository Issues

- Backend Java sources are in root `src/`, while Maven and Docker configuration are in `backend/`; Maven is configured to compile the root source tree.
- The frontend contains duplicate legacy pages and routers that should be reconciled or removed.
- The frontend includes hardcoded local API URLs.
- The frontend currently emits React/ESLint warnings and should be cleaned before CI is configured to treat warnings as errors.
- Media storage is local or ephemeral in Kubernetes unless the optional S3 provider is enabled.
- Legacy seed SQL and committed media files may require review before production use.

## Contributing

1. Create a feature branch.
2. Make focused backend or frontend changes.
3. Run the relevant tests and build.
4. Add or update documentation.
5. Open a pull request.

See [CONTRIBUTORS.md](CONTRIBUTORS.md) for project contributors.
