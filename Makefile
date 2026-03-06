.PHONY: dev prod both down

dev:
	docker compose --profile dev up -d --build

prod:
	docker compose --profile prd up -d --build

both:
	docker compose --profile both up -d --build

down:
	docker compose --profile "*" down --remove-orphans
