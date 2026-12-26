variable "region" {
  type    = string
  default = "eu-west-1"
}
variable "public_subnet_id" {
  type        = string
  description = "Existing public subnet with an internet gateway route and DNS."
}
variable "domain" {
  type = string
  validation {
    condition     = can(regex("^[a-z0-9][a-z0-9.-]+[.][a-z]+$", var.domain))
    error_message = "Enter a DNS hostname without a scheme."
  }
}
variable "web_cidr" {
  type        = string
  description = "IPv4 range allowed to reach HTTPS. Prefer a single reviewer IP."
  validation {
    condition     = can(cidrnetmask(var.web_cidr))
    error_message = "Supply an IPv4 CIDR."
  }
}
variable "instance_type" {
  type    = string
  default = "t3.medium"
}
variable "volume_gib" {
  type    = number
  default = 32
}
variable "enable_backups" {
  type    = bool
  default = false
}
