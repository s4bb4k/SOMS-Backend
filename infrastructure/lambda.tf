# Lambda Publisher CloudWatch log group

resource "aws_cloudwatch_log_group" "publisher" {
  name              = "/aws/lambda/${var.project_name}-${var.environment}-publisher"
  retention_in_days = 7
}

# Lambda Publisher

resource "aws_lambda_function" "publisher" {
  function_name = "${var.project_name}-${var.environment}-publisher"

  description = "Publishes transactional outbox events to Amazon EventBridge"

  role = aws_iam_role.publisher.arn

  runtime = "java21"
  handler = "org.springframework.cloud.function.adapter.aws.FunctionInvoker::handleRequest"

  architectures = ["x86_64"]

  memory_size = 512
  timeout     = 30

  filename = "${path.module}/../soms-publisher/target/soms-publisher-0.0.1-SNAPSHOT-aws.jar"

  source_code_hash = filebase64sha256(
    "${path.module}/../soms-publisher/target/soms-publisher-0.0.1-SNAPSHOT-aws.jar"
  )

  ephemeral_storage {
    size = 512
  }

  environment {
    variables = {
      ORDERS_TABLE_NAME = aws_dynamodb_table.orders.name
      EVENT_BUS_NAME    = aws_cloudwatch_event_bus.orders.name
      MAIN_CLASS        = "com.soms.publisher.SomsPublisherApplication"
    }
  }

  depends_on = [
    aws_iam_role_policy.publisher,
    aws_iam_role_policy_attachment.publisher_logs,
    aws_cloudwatch_log_group.publisher
  ]
}
