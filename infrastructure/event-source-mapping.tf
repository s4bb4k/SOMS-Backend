# DynamoDB Streams to Lambda Publisher

resource "aws_lambda_event_source_mapping" "publisher" {
  event_source_arn = aws_dynamodb_table.orders.stream_arn
  function_name    = aws_lambda_function.publisher.arn

  enabled           = true
  starting_position = "TRIM_HORIZON"

  batch_size                         = 10
  maximum_batching_window_in_seconds = 0
  parallelization_factor             = 1

  maximum_retry_attempts        = -1
  maximum_record_age_in_seconds = -1

  filter_criteria {
    filter {
      pattern = jsonencode({
        eventName = ["INSERT"]

        dynamodb = {
          NewImage = {
            entityType = {
              S = ["OUTBOX"]
            }

            eventType = {
              S = ["ORDER_CREATED"]
            }

            status = {
              S = ["PENDING"]
            }
          }
        }
      })
    }
  }

  depends_on = [
    aws_iam_role_policy.publisher,
    aws_iam_role_policy_attachment.publisher_logs,
    aws_cloudwatch_event_target.orders_queue,
    aws_sqs_queue_policy.orders_eventbridge
  ]
}

# ==================================================
# SQS -> Lambda Worker
# ==================================================

resource "aws_lambda_event_source_mapping" "worker" {

  event_source_arn = aws_sqs_queue.orders.arn

  function_name = aws_lambda_function.worker.arn

  enabled = true

  batch_size = 10

  maximum_batching_window_in_seconds = 0

  function_response_types = [
    "ReportBatchItemFailures"
  ]

  depends_on = [
    aws_iam_role_policy.worker,
    aws_iam_role_policy_attachment.worker_logs
  ]
}
