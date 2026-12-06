resource "aws_cloudwatch_dashboard" "soms" {
  dashboard_name = "${var.project_name}-${var.environment}-dashboard"

  dashboard_body = jsonencode({
    widgets = [

      # API Gateway - Requests
      {
        type   = "metric"
        x      = 0
        y      = 0
        width  = 12
        height = 6

        properties = {
          title  = "API Gateway - Requests"
          region = var.aws_region
          view   = "timeSeries"
          period = 60
          stat   = "Sum"

          metrics = [
            ["AWS/ApiGateway", "Count", "ApiId",
            aws_apigatewayv2_api.orders.id]
          ]
        }
      },

      # API Gateway - Latency
      {
        type   = "metric"
        x      = 12
        y      = 0
        width  = 12
        height = 6

        properties = {
          title  = "API Gateway - Latency (ms)"
          region = var.aws_region
          view   = "timeSeries"
          period = 60

          metrics = [
            ["AWS/ApiGateway", "Latency", "ApiId",
              aws_apigatewayv2_api.orders.id,
            { stat = "p50", label = "p50" }],

            ["AWS/ApiGateway", "Latency", "ApiId",
              aws_apigatewayv2_api.orders.id,
            { stat = "p95", label = "p95" }]
          ]
        }
      },

      # Lambda - Invocations
      {
        type   = "metric"
        x      = 0
        y      = 6
        width  = 12
        height = 6

        properties = {
          title  = "Lambda - Invocations"
          region = var.aws_region
          view   = "timeSeries"
          period = 60
          stat   = "Sum"

          metrics = [
            ["AWS/Lambda", "Invocations", "FunctionName",
            aws_lambda_function.api.function_name],

            ["AWS/Lambda", "Invocations", "FunctionName",
            aws_lambda_function.publisher.function_name],

            ["AWS/Lambda", "Invocations", "FunctionName",
            aws_lambda_function.worker.function_name]
          ]
        }
      },

      # Lambda - Errors
      {
        type   = "metric"
        x      = 12
        y      = 6
        width  = 12
        height = 6

        properties = {
          title  = "Lambda - Errors"
          region = var.aws_region
          view   = "timeSeries"
          period = 60
          stat   = "Sum"

          metrics = [
            ["AWS/Lambda", "Errors", "FunctionName",
            aws_lambda_function.api.function_name],

            ["AWS/Lambda", "Errors", "FunctionName",
            aws_lambda_function.publisher.function_name],

            ["AWS/Lambda", "Errors", "FunctionName",
            aws_lambda_function.worker.function_name]
          ]
        }
      },

      # SQS - Pending messages
      {
        type   = "metric"
        x      = 0
        y      = 12
        width  = 12
        height = 6

        properties = {
          title  = "SQS - Pending Messages"
          region = var.aws_region
          view   = "timeSeries"
          period = 60
          stat   = "Maximum"

          metrics = [
            ["AWS/SQS", "ApproximateNumberOfMessagesVisible",
            "QueueName", aws_sqs_queue.orders.name],

            ["AWS/SQS", "ApproximateNumberOfMessagesNotVisible",
            "QueueName", aws_sqs_queue.orders.name]
          ]
        }
      },

      # DLQ - Failed messages
      {
        type   = "metric"
        x      = 12
        y      = 12
        width  = 12
        height = 6

        properties = {
          title  = "DLQ - Failed Messages"
          region = var.aws_region
          view   = "timeSeries"
          period = 60
          stat   = "Maximum"

          metrics = [
            ["AWS/SQS", "ApproximateNumberOfMessagesVisible",
            "QueueName", aws_sqs_queue.orders_dlq.name]
          ]
        }
      }
    ]
  })
}