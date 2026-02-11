# Terraform Infrastructure for URL Shortener Platform

This directory contains Terraform modules for provisioning the complete AWS infrastructure.

## Modules

- `vpc` - VPC, subnets, security groups
- `eks` - Kubernetes cluster
- `elasticache` - Redis cluster
- `keyspaces` - Amazon Keyspaces (Cassandra)
- `msk` - Amazon MSK (Kafka)
- `rds` - PostgreSQL database
- `clickhouse` - ClickHouse cluster on EC2

## Quick Start

```bash
# Initialize
terraform init

# Plan
terraform plan -var-file=environments/production.tfvars

# Apply
terraform apply -var-file=environments/production.tfvars
```

## Prerequisites

- AWS CLI configured
- Terraform >= 1.5
- kubectl
