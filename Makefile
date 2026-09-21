.PHONY: build test clean docker-build docker-up docker-down docker-reset proto-gen lint static-analysis migrate seed e2e help

help: ## Show this help
	@grep -E '^[a-zA-Z0-9_-]+:.*?## .*$$' $(MAKEFILE_LIST) | awk 'BEGIN {FS = ":.*?## "}; {printf "\033[36m%-20s\033[0m %s\n", $$1, $$2}'

build: ## Build the project (skip tests)
	./mvnw clean install -DskipTests

test: ## Run unit and integration tests
	./mvnw verify

clean: ## Clean target directories
	./mvnw clean

docker-build: ## Build all Docker images
	docker-compose build

docker-up: ## Start infrastructure containers
	docker-compose up -d

docker-down: ## Stop local containers and preserve data
	docker-compose down

docker-reset: ## Stop containers and delete local volumes
	docker-compose down -v

proto-gen: ## Generate gRPC Java files from Protobuf
	./mvnw -pl services/proto-contracts generate-sources

lint: ## Run code linter
	./mvnw checkstyle:check

static-analysis: ## Run SpotBugs static analysis
	./mvnw -DskipTests package spotbugs:check

migrate: ## Run database migrations
	./scripts/migrate.sh

seed: ## Seed database with initial data
	./scripts/seed.sh

e2e: ## Run the local end-to-end smoke test
	./scripts/e2e-test.sh
