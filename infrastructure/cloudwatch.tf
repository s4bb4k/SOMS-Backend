# ==================================================
# Dead Letter Queue Alarm
# ==================================================

resource "aws_cloudwatch_metric_alarm" "orders_dlq" {
  alarm_name        = "${var.project_name}-${var.environment}-dlq-messages"
  alarm_description = "Detects messages in the orders dead letter queue"

  namespace   = "AWS/SQS"
  metric_name = "ApproximateNumberOfMessagesVisible"
  statistic   = "Maximum"

  period              = 60
  evaluation_periods  = 1
  datapoints_to_alarm = 1

  threshold           = 1
  comparison_operator = "GreaterThanOrEqualToThreshold"
  treat_missing_data  = "notBreaching"

  dimensions = {
    QueueName = aws_sqs_queue.orders_dlq.name
  }

  alarm_actions = [
    aws_sns_topic.alerts.arn
  ]

  ok_actions = [
    aws_sns_topic.alerts.arn
  ]
}

# ==================================================
# Lambda Publisher Errors Alarm
# ==================================================

resource "aws_cloudwatch_metric_alarm" "publisher_errors" {
  alarm_name        = "${var.project_name}-${var.environment}-publisher-errors"
  alarm_description = "Detects errors in the publisher Lambda function"

  namespace   = "AWS/Lambda"
  metric_name = "Errors"
  statistic   = "Sum"

  period              = 60
  evaluation_periods  = 1
  datapoints_to_alarm = 1

  threshold           = 1
  comparison_operator = "GreaterThanOrEqualToThreshold"
  treat_missing_data  = "notBreaching"

  dimensions = {
    FunctionName = aws_lambda_function.publisher.function_name
  }

  alarm_actions = [
    aws_sns_topic.alerts.arn
  ]
}

# ==================================================
# Lambda Worker Errors Alarm
# ==================================================

resource "aws_cloudwatch_metric_alarm" "worker_errors" {
  alarm_name        = "${var.project_name}-${var.environment}-worker-errors"
  alarm_description = "Detects invocation errors in the worker Lambda function"

  namespace   = "AWS/Lambda"
  metric_name = "Errors"
  statistic   = "Sum"

  period              = 60
  evaluation_periods  = 1
  datapoints_to_alarm = 1

  threshold           = 1
  comparison_operator = "GreaterThanOrEqualToThreshold"
  treat_missing_data  = "notBreaching"

  dimensions = {
    FunctionName = aws_lambda_function.worker.function_name
  }

  alarm_actions = [
    aws_sns_topic.alerts.arn
  ]
}