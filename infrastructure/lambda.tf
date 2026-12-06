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

# ==================================================
# Lambda Worker CloudWatch Log Group
# ==================================================

resource "aws_cloudwatch_log_group" "worker" {
  name              = "/aws/lambda/${var.project_name}-${var.environment}-worker"
  retention_in_days = 7
}

# ==================================================
# Lambda Worker
# ==================================================

resource "aws_lambda_function" "worker" {
  function_name = "${var.project_name}-${var.environment}-worker"

  description = "Processes asynchronous order events from Amazon SQS"

  role = aws_iam_role.worker.arn

  runtime = "java21"

  handler = "org.springframework.cloud.function.adapter.aws.FunctionInvoker::handleRequest"

  architectures = ["x86_64"]

  memory_size = 512

  timeout = 30

  filename = "${path.module}/../soms-worker/target/soms-worker-0.0.1-SNAPSHOT-aws.jar"

  source_code_hash = filebase64sha256(
    "${path.module}/../soms-worker/target/soms-worker-0.0.1-SNAPSHOT-aws.jar"
  )

  ephemeral_storage {
    size = 512
  }

  environment {
    variables = {
      ORDERS_TABLE_NAME = aws_dynamodb_table.orders.name
      MAIN_CLASS        = "com.soms.worker.SomsWorkerApplication"
    }
  }

  depends_on = [
    aws_iam_role_policy.worker,
    aws_iam_role_policy_attachment.worker_logs,
    aws_cloudwatch_log_group.worker
  ]
}

# ==================================================
# Lambda API CloudWatch Log Group
# ==================================================

resource "aws_cloudwatch_log_group" "api" {
  name              = "/aws/lambda/${var.project_name}-${var.environment}-api"
  retention_in_days = 7
}

# ==================================================
# Lambda API
# ==================================================

resource "aws_lambda_function" "api" {
  function_name = "${var.project_name}-${var.environment}-api"

  role    = aws_iam_role.api.arn
  runtime = "java21"

  handler = "com.soms.api.adapter.in.lambda.ApiLambdaHandler::handleRequest"

  architectures = ["x86_64"]

  memory_size = 512
  timeout     = 30

  filename = "${path.module}/../soms-api/target/soms-api-0.0.1-SNAPSHOT-aws.jar"

  source_code_hash = filebase64sha256(
    "${path.module}/../soms-api/target/soms-api-0.0.1-SNAPSHOT-aws.jar"
  )

  ephemeral_storage {
    size = 512
  }

  environment {
    variables = {
      ORDERS_TABLE_NAME = aws_dynamodb_table.orders.name
    }
  }

  depends_on = [
    aws_iam_role_policy.api,
    aws_iam_role_policy_attachment.api_logs,
    aws_cloudwatch_log_group.api
  ]
}