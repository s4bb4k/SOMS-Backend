# Dead Letter Queue

resource "aws_sqs_queue" "orders_dlq" {
  name = "${var.project_name}-${var.environment}-orders-dlq"

  fifo_queue = false

  message_retention_seconds  = 1209600
  visibility_timeout_seconds = 30
  receive_wait_time_seconds  = 20

  sqs_managed_sse_enabled = true
}

# Orders processing queue

resource "aws_sqs_queue" "orders" {
  name = "${var.project_name}-${var.environment}-orders-queue"

  fifo_queue = false

  message_retention_seconds  = 345600
  visibility_timeout_seconds = 180
  receive_wait_time_seconds  = 20

  sqs_managed_sse_enabled = true

  redrive_policy = jsonencode({
    deadLetterTargetArn = aws_sqs_queue.orders_dlq.arn
    maxReceiveCount     = 5
  })
}

# Restrict DLQ usage to the orders queue

resource "aws_sqs_queue_redrive_allow_policy" "orders_dlq" {
  queue_url = aws_sqs_queue.orders_dlq.id

  redrive_allow_policy = jsonencode({
    redrivePermission = "byQueue"

    sourceQueueArns = [
      aws_sqs_queue.orders.arn
    ]
  })
}
