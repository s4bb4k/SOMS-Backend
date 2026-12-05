# Lambda Publisher execution role

resource "aws_iam_role" "publisher" {
  name = "${var.project_name}-${var.environment}-publisher-role"

  assume_role_policy = jsonencode({
    Version = "2012-10-17"

    Statement = [
      {
        Effect = "Allow"

        Principal = {
          Service = "lambda.amazonaws.com"
        }

        Action = "sts:AssumeRole"
      }
    ]
  })
}

# Publisher permissions

resource "aws_iam_role_policy" "publisher" {
  name = "${var.project_name}-${var.environment}-publisher-policy"
  role = aws_iam_role.publisher.id

  policy = jsonencode({
    Version = "2012-10-17"

    Statement = [
      {
        Sid    = "OutboxAccess"
        Effect = "Allow"

        Action = [
          "dynamodb:GetItem",
          "dynamodb:UpdateItem"
        ]

        Resource = aws_dynamodb_table.orders.arn
      },
      {
        Sid    = "DynamoDBStreamAccess"
        Effect = "Allow"

        Action = [
          "dynamodb:DescribeStream",
          "dynamodb:GetRecords",
          "dynamodb:GetShardIterator"
        ]

        Resource = "${aws_dynamodb_table.orders.arn}/stream/*"
      },
      {
        Sid    = "ListDynamoDBStreams"
        Effect = "Allow"

        Action = [
          "dynamodb:ListStreams"
        ]

        Resource = "*"
      },
      {
        Sid    = "EventBridgePublication"
        Effect = "Allow"

        Action = [
          "events:PutEvents"
        ]

        Resource = aws_cloudwatch_event_bus.orders.arn
      }
    ]
  })
}

# CloudWatch Logs permissions

resource "aws_iam_role_policy_attachment" "publisher_logs" {
  role = aws_iam_role.publisher.name

  policy_arn = "arn:aws:iam::aws:policy/service-role/AWSLambdaBasicExecutionRole"
}
