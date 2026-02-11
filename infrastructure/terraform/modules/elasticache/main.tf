# ElastiCache (Redis) Module

variable "environment" {
  type = string
}

variable "vpc_id" {
  type = string
}

variable "private_subnet_ids" {
  type = list(string)
}

variable "security_group_ids" {
  type = list(string)
}

# Subnet Group
resource "aws_elasticache_subnet_group" "main" {
  name       = "urlshortener-${var.environment}-redis"
  subnet_ids = var.private_subnet_ids
  
  tags = {
    Name = "urlshortener-${var.environment}-redis-subnet"
  }
}

# Parameter Group
resource "aws_elasticache_parameter_group" "main" {
  name   = "urlshortener-${var.environment}-redis"
  family = "redis7"
  
  parameter {
    name  = "maxmemory-policy"
    value = "allkeys-lru"
  }
  
  parameter {
    name  = "notify-keyspace-events"
    value = "Ex"
  }
  
  tags = {
    Name = "urlshortener-${var.environment}-redis-params"
  }
}

# Redis Cluster
resource "aws_elasticache_replication_group" "main" {
  replication_group_id       = "urlshortener-${var.environment}"
  description                = "Redis cluster for URL shortener"
  node_type                  = "cache.r7g.large"
  num_node_groups            = 3
  replicas_per_node_group    = 2
  port                       = 6379
  parameter_group_name       = aws_elasticache_parameter_group.main.name
  subnet_group_name          = aws_elasticache_subnet_group.main.name
  security_group_ids         = var.security_group_ids
  automatic_failover_enabled = true
  multi_az_enabled           = true
  at_rest_encryption_enabled = true
  transit_encryption_enabled = true
  snapshot_retention_limit   = 7
  snapshot_window            = "03:00-05:00"
  maintenance_window         = "sun:05:00-sun:07:00"
  
  tags = {
    Name = "urlshortener-${var.environment}-redis"
  }
}

# Outputs
output "redis_endpoint" {
  value = aws_elasticache_replication_group.main.configuration_endpoint_address
}

output "redis_port" {
  value = aws_elasticache_replication_group.main.port
}
