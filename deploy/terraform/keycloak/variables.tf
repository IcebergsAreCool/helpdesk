variable "realm_id" {
  description = "The company realm, which the identity team manages"
  type        = string
  default     = "company"
}

variable "host" {
  description = "The host name of the helpdesk in this environment, such as helpdesk.example.com"
  type        = string
}

variable "partners" {
  description = "Partner systems: partner ID => the customer ID of the organization the partner works for"
  type        = map(string)
  default     = {}
}
