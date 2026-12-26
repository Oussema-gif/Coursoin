output "instance_id" {
  value = aws_instance.host.id
}
output "dns_a_record" {
  value = { name = var.domain, address = aws_instance.host.public_ip }
}
output "backup_bucket" {
  value = one(aws_s3_bucket.backup[*].id)
}
