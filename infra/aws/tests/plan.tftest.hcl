# Runs against a mocked provider: no account, no credentials, no cost.
mock_provider "aws" {
  mock_data "aws_availability_zones" {
    defaults = { names = ["eu-central-1a", "eu-central-1b"] }
  }
  mock_data "aws_iam_policy_document" {
    defaults = { json = "{\"Version\":\"2012-10-17\",\"Statement\":[]}" }
  }
}

variables {
  image_tag       = "test"
  domain          = "termini.example.com"
  certificate_arn = "arn:aws:acm:eu-central-1:123456789012:certificate/test"
}

run "refuses_to_run_until_costs_are_accepted" {
  command         = plan
  expect_failures = [var.accept_costs]
}

run "database_is_private_encrypted_and_protected" {
  command = plan

  variables {
    accept_costs = true
  }

  assert {
    condition     = !aws_db_instance.main.publicly_accessible && aws_db_instance.main.storage_encrypted
    error_message = "The database must be private and encrypted."
  }
  assert {
    condition     = aws_db_instance.main.deletion_protection && aws_db_instance.main.backup_retention_period >= 7
    error_message = "Patient data must be backed up and protected from deletion."
  }
  assert {
    condition     = aws_lb_listener.http.default_action[0].type == "redirect"
    error_message = "Plain HTTP must only redirect."
  }
}
