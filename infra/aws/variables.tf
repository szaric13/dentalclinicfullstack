variable "accept_costs" {
  description = "These resources cost money every hour. Nothing can be planned or created until this is true."
  type        = bool
  default     = false

  validation {
    condition     = var.accept_costs
    error_message = "This configuration creates paid AWS resources. Read infra/aws/README.md, then set accept_costs = true."
  }
}

variable "region" {
  type    = string
  default = "eu-central-1"
}

variable "name" {
  type    = string
  default = "dental-clinic"
}

variable "image_tag" {
  description = "Tag of the image in the created ECR repository."
  type        = string
}

variable "domain" {
  description = "Host name under which the clinic is opened, e.g. termini.example.com."
  type        = string
}

variable "certificate_arn" {
  description = "Validated ACM certificate for the domain, in the same region."
  type        = string
}

variable "admin_email" {
  description = "The doctor with this address becomes an administrator."
  type        = string
  default     = ""
}

variable "db_instance_class" {
  type    = string
  default = "db.t4g.micro"
}
