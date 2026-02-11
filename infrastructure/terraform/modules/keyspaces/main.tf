# Amazon Keyspaces (Cassandra) Module

variable "environment" {
  type = string
}

# Keyspace
resource "aws_keyspaces_keyspace" "main" {
  name = "urlshortener_${var.environment}"
  
  tags = {
    Name = "urlshortener-${var.environment}-keyspace"
  }
}

# URLs Table
resource "aws_keyspaces_table" "urls" {
  keyspace_name = aws_keyspaces_keyspace.main.name
  table_name    = "urls"
  
  schema_definition {
    column {
      name = "short_code"
      type = "text"
    }
    column {
      name = "original_url"
      type = "text"
    }
    column {
      name = "user_id"
      type = "text"
    }
    column {
      name = "created_at"
      type = "timestamp"
    }
    column {
      name = "expires_at"
      type = "timestamp"
    }
    column {
      name = "is_active"
      type = "boolean"
    }
    column {
      name = "is_custom_alias"
      type = "boolean"
    }
    column {
      name = "branded_domain"
      type = "text"
    }
    
    partition_key {
      name = "short_code"
    }
  }
  
  capacity_specification {
    throughput_mode = "PAY_PER_REQUEST"
  }
  
  point_in_time_recovery {
    status = "ENABLED"
  }
  
  encryption_specification {
    type = "AWS_OWNED_KMS_KEY"
  }
  
  ttl {
    status = "ENABLED"
  }
  
  tags = {
    Name = "urlshortener-${var.environment}-urls"
  }
}

# URLs by User Table
resource "aws_keyspaces_table" "urls_by_user" {
  keyspace_name = aws_keyspaces_keyspace.main.name
  table_name    = "urls_by_user"
  
  schema_definition {
    column {
      name = "user_id"
      type = "uuid"
    }
    column {
      name = "created_at"
      type = "timestamp"
    }
    column {
      name = "short_code"
      type = "text"
    }
    column {
      name = "original_url"
      type = "text"
    }
    
    partition_key {
      name = "user_id"
    }
    
    clustering_key {
      name     = "created_at"
      order_by = "DESC"
    }
    
    clustering_key {
      name     = "short_code"
      order_by = "ASC"
    }
  }
  
  capacity_specification {
    throughput_mode = "PAY_PER_REQUEST"
  }
  
  tags = {
    Name = "urlshortener-${var.environment}-urls-by-user"
  }
}

# Outputs
output "keyspace_name" {
  value = aws_keyspaces_keyspace.main.name
}

output "endpoint" {
  value = "cassandra.${data.aws_region.current.name}.amazonaws.com"
}

data "aws_region" "current" {}
