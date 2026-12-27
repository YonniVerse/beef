.PHONY: setup up down ci

setup:
	./bin/setup

up:
	docker compose up -d --wait

down:
	docker compose down

ci:
	./bin/ci
