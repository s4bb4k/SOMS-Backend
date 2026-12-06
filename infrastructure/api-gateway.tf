# ==================================================
# HTTP API Gateway
# ==================================================

resource "aws_apigatewayv2_api" "orders" {
  name          = "${var.project_name}-${var.environment}-api"
  protocol_type = "HTTP"

  description = "SOMS Order Management HTTP API"
}

# ==================================================
# Lambda API Integration
# ==================================================

resource "aws_apigatewayv2_integration" "api" {
  api_id = aws_apigatewayv2_api.orders.id

  integration_type   = "AWS_PROXY"
  integration_uri    = aws_lambda_function.api.invoke_arn
  integration_method = "POST"

  payload_format_version = "2.0"
  timeout_milliseconds   = 30000
}

# ==================================================
# POST /orders
# ==================================================

resource "aws_apigatewayv2_route" "create_order" {
  api_id = aws_apigatewayv2_api.orders.id

  route_key = "POST /orders"
  target    = "integrations/${aws_apigatewayv2_integration.api.id}"

  authorization_type = "JWT"
  authorizer_id      = aws_apigatewayv2_authorizer.cognito.id
}

# ==================================================
# GET /orders/{id}
# ==================================================

resource "aws_apigatewayv2_route" "get_order" {
  api_id = aws_apigatewayv2_api.orders.id

  route_key = "GET /orders/{id}"
  target    = "integrations/${aws_apigatewayv2_integration.api.id}"

  authorization_type = "JWT"
  authorizer_id      = aws_apigatewayv2_authorizer.cognito.id
}

# ==================================================
# Default Stage
# ==================================================

resource "aws_apigatewayv2_stage" "default" {
  api_id = aws_apigatewayv2_api.orders.id

  name        = "$default"
  auto_deploy = true

  default_route_settings {
    throttling_burst_limit = 100
    throttling_rate_limit  = 50
  }
}

# ==================================================
# API Gateway Lambda Permission
# ==================================================

resource "aws_lambda_permission" "api_gateway" {
  statement_id = "AllowExecutionFromAPIGateway"

  action        = "lambda:InvokeFunction"
  function_name = aws_lambda_function.api.function_name
  principal     = "apigateway.amazonaws.com"

  source_arn = "${aws_apigatewayv2_api.orders.execution_arn}/*/*"
}

# ==================================================
# Cognito JWT Authorizer
# ==================================================

resource "aws_apigatewayv2_authorizer" "cognito" {
  api_id = aws_apigatewayv2_api.orders.id

  name            = "${var.project_name}-${var.environment}-authorizer"
  authorizer_type = "JWT"

  identity_sources = [
    "$request.header.Authorization"
  ]

  jwt_configuration {
    audience = [
      aws_cognito_user_pool_client.api.id
    ]

    issuer = "https://cognito-idp.${var.aws_region}.amazonaws.com/${aws_cognito_user_pool.users.id}"
  }
}
