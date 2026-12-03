# K6 tests

This is a set of [k6](https://k6.io) tests.

To invoke k6 tests use `run_performance_test.sh` script.


## How to run 🚀

Use this command to launch the tests:

``` shell
sh run_performance_test.sh <local|dev|uat> <load|stress|spike|...> <script-filename> <DB-name> <subkey> <generate-zipped> <template-file-name>
```
> **Note** \
> <generate-zipped> is a boolean field. It is optional (true/false, default is false) \
> <template-file-name> is the name of the zip file that contains the PDF template. It is optional (you must specify only the file name without the extension)

## Receipts with multiple payment items

Set `CART_ITEM_COUNT` to an integer from `1` to `5` in the performance pipeline or when invoking the local runner. The default is `1`, which preserves the original payload. For larger carts, the generated items have distinct payment references, payees and amounts, and the totals are recalculated. Leave `CART_ITEM_COUNT` at its default when using `DATA_FILE_PATH` to supply a fixed payload.

```sh
CART_ITEM_COUNT=3 sh run_performance_test.sh uat_java constant pdf_engine pdf_enginek6 "$SUBSCRIPTION_KEY" false template
```