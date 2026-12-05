# EventBridge custom event bus

resource "aws_cloudwatch_event_bus" "orders" {
  name = "${var.project_name}-${var.environment}-events"

  lifecycle {
    prevent_destroy = true
  }
}

# Order created event rule

resource "aws_cloudwatch_event_rule" "order_created" {
  name           = "${var.project_name}-${var.environment}-order-created"
  description    = "Routes ORDER_CREATED events to the orders processing queue"
  event_bus_name = aws_cloudwatch_event_bus.orders.name

  state = "ENABLED"

  event_pattern = jsonencode({
    source = [
      "soms.orders"
    ]

    "detail-type" = [
      "ORDER_CREATED"
    ]
  })
}

# Allow EventBridge to send messages to SQS

resource "aws_sqs_queue_policy" "orders_eventbridge" {
  queue_url = aws_sqs_queue.orders.id

  policy = jsonencode({
    Version = "2012-10-17"

    Statement = [
      {
        Sid    = "AllowEventBridgeSendMessage"
        Effect = "Allow"

        Principal = {
          Service = "events.amazonaws.com"
        }

        Action = "sqs:SendMessage"

        Resource = aws_sqs_queue.orders.arn

        Condition = {
          ArnEquals = {
            "aws:SourceArn" = aws_cloudwatch_event_rule.order_created.arn
          }
        }
      }
    ]
  })
}

# EventBridge target: Orders SQS queue

resource "aws_cloudwatch_event_target" "orders_queue" {
  rule           = aws_cloudwatch_event_rule.order_created.name
  event_bus_name = aws_cloudwatch_event_bus.orders.name

  target_id = "OrdersQueue"
  arn       = aws_sqs_queue.orders.arn

  retry_policy {
    maximum_event_age_in_seconds = 86400
    maximum_retry_attempts       = 185
  }

  depends_on = [
    aws_sqs_queue_policy.orders_eventbridge
  ]
}
