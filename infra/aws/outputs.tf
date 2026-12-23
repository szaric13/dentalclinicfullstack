output "load_balancer" {
  description = "Point the domain's CNAME record here."
  value       = aws_lb.main.dns_name
}

output "image_repository" {
  value = aws_ecr_repository.app.repository_url
}

output "jwt_secret_name" {
  description = "Set its value before the first deployment."
  value       = aws_secretsmanager_secret.jwt.name
}
