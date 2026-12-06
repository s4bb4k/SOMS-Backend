output "orders_table_name" {
  description = "DynamoDB orders table name"
  value       = aws_dynamodb_table.orders.name
}

output "orders_table_arn" {
  description = "DynamoDB orders table ARN"
  value       = aws_dynamodb_table.orders.arn
}

output "orders_stream_arn" {
  description = "DynamoDB Streams ARN"
  value       = aws_dynamodb_table.orders.stream_arn
}

output "event_bus_name" {
  description = "EventBridge event bus name"
  value       = aws_cloudwatch_event_bus.orders.name
}

output "event_bus_arn" {
  description = "EventBridge event bus ARN"
  value       = aws_cloudwatch_event_bus.orders.arn
}

output "publisher_role_name" {
  description = "Lambda Publisher execution role name"
  value       = aws_iam_role.publisher.name
}

output "publisher_role_arn" {
  description = "Lambda Publisher execution role ARN"
  value       = aws_iam_role.publisher.arn
}

output "publisher_function_name" {
  description = "Lambda Publisher function name"
  value       = aws_lambda_function.publisher.function_name
}

output "publisher_function_arn" {
  description = "Lambda Publisher function ARN"
  value       = aws_lambda_function.publisher.arn
}

output "publisher_log_group_name" {
  description = "Lambda Publisher CloudWatch log group"
  value       = aws_cloudwatch_log_group.publisher.name
}

output "orders_queue_name" {
  description = "Orders SQS queue name"
  value       = aws_sqs_queue.orders.name
}

output "orders_queue_url" {
  description = "Orders SQS queue URL"
  value       = aws_sqs_queue.orders.url
}

output "orders_queue_arn" {
  description = "Orders SQS queue ARN"
  value       = aws_sqs_queue.orders.arn
}

output "orders_dlq_name" {
  description = "Orders dead letter queue name"
  value       = aws_sqs_queue.orders_dlq.name
}

output "orders_dlq_url" {
  description = "Orders dead letter queue URL"
  value       = aws_sqs_queue.orders_dlq.url
}

output "orders_dlq_arn" {
  description = "Orders dead letter queue ARN"
  value       = aws_sqs_queue.orders_dlq.arn
}

output "order_created_rule_name" {
  description = "EventBridge order created rule name"
  value       = aws_cloudwatch_event_rule.order_created.name
}

output "order_created_rule_arn" {
  description = "EventBridge order created rule ARN"
  value       = aws_cloudwatch_event_rule.order_created.arn
}

output "orders_event_target_id" {
  description = "EventBridge orders queue target ID"
  value       = aws_cloudwatch_event_target.orders_queue.target_id
}

output "publisher_event_source_mapping_uuid" {
  description = "DynamoDB Streams publisher event source mapping UUID"
  value       = aws_lambda_event_source_mapping.publisher.uuid
}

output "publisher_event_source_mapping_state" {
  description = "Publisher event source mapping state"
  value       = aws_lambda_event_source_mapping.publisher.state
}

output "worker_role_name" {
  description = "IAM role name for the Lambda Worker"
  value       = aws_iam_role.worker.name
}

output "worker_role_arn" {
  description = "IAM role ARN for the Lambda Worker"
  value       = aws_iam_role.worker.arn
}

# ==================================================
# Lambda Worker Outputs
# ==================================================

output "worker_function_name" {
  description = "Name of the Lambda Worker"
  value       = aws_lambda_function.worker.function_name
}

output "worker_function_arn" {
  description = "ARN of the Lambda Worker"
  value       = aws_lambda_function.worker.arn
}

output "worker_log_group_name" {
  description = "CloudWatch log group for the Lambda Worker"
  value       = aws_cloudwatch_log_group.worker.name
}

output "worker_event_source_mapping_uuid" {
  description = "UUID of the SQS event source mapping"
  value       = aws_lambda_event_source_mapping.worker.uuid
}

output "worker_event_source_mapping_state" {
  description = "State of the SQS event source mapping"
  value       = aws_lambda_event_source_mapping.worker.state
}

output "api_role_name" {
  description = "IAM role name for Lambda API"
  value       = aws_iam_role.api.name
}

output "api_role_arn" {
  description = "IAM role ARN for Lambda API"
  value       = aws_iam_role.api.arn
}

output "api_function_name" {
  description = "API Lambda function name"
  value       = aws_lambda_function.api.function_name
}

output "api_function_arn" {
  description = "API Lambda function ARN"
  value       = aws_lambda_function.api.arn
}

output "api_log_group_name" {
  description = "API CloudWatch log group name"
  value       = aws_cloudwatch_log_group.api.name
}

output "api_gateway_id" {
  description = "HTTP API Gateway ID"
  value       = aws_apigatewayv2_api.orders.id
}

output "api_gateway_url" {
  description = "SOMS public API endpoint"
  value       = aws_apigatewayv2_api.orders.api_endpoint
}

output "api_gateway_stage" {
  description = "HTTP API Gateway deployment stage"
  value       = aws_apigatewayv2_stage.default.name
}

output "cognito_user_pool_id" {
  description = "Cognito User Pool ID"
  value       = aws_cognito_user_pool.users.id
}

output "cognito_client_id" {
  description = "Cognito App Client ID"
  value       = aws_cognito_user_pool_client.api.id
}

output "cognito_issuer" {
  description = "Cognito JWT issuer URL"
  value       = "https://cognito-idp.${var.aws_region}.amazonaws.com/${aws_cognito_user_pool.users.id}"
}

output "api_gateway_authorizer_id" {
  description = "Cognito JWT Authorizer ID"
  value       = aws_apigatewayv2_authorizer.cognito.id
}

output "alerts_topic_arn" {
  description = "SNS alerts topic ARN"
  value       = aws_sns_topic.alerts.arn
}

output "alerts_topic_name" {
  description = "SNS alerts topic name"
  value       = aws_sns_topic.alerts.name
}

output "dlq_alarm_name" {
  description = "CloudWatch DLQ alarm name"
  value       = aws_cloudwatch_metric_alarm.orders_dlq.alarm_name
}

output "publisher_errors_alarm_name" {
  description = "CloudWatch publisher errors alarm name"
  value       = aws_cloudwatch_metric_alarm.publisher_errors.alarm_name
}

output "worker_errors_alarm_name" {
  description = "CloudWatch worker errors alarm name"
  value       = aws_cloudwatch_metric_alarm.worker_errors.alarm_name
}

output "cloudwatch_dashboard_name" {
  description = "SOMS monitoring dashboard name"
  value       = aws_cloudwatch_dashboard.soms.dashboard_name
}