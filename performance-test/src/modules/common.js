
function randomString(length, charset) {
    let res = '';
    while (length--) res += charset[(Math.random() * charset.length) | 0];
    return res;
}

export function retrieveInputData(cartItemCount = 1) {
    const data = {
		"transaction": {
			"id": randomString(36, "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz01234567890123456789"),
			"timestamp": "2020-07-10 15:00:00.000",
			"amount": 300.00,
			"psp": {
				"name": "Nexi",
				"fee": {
					"amount": 2.00
				}
			},
			"rrn": "1234567890",
			"paymentMethod": {
				"name": "Visa *1234",
				"logo": "https://...",
				"accountHolder": "Marzia Roccaraso",
				"extraFee": false
			},
			"authCode": "9999999999"
		},
		"user": {
			"data": {
				"firstName": "Marzia",
				"lastName": "Roccaraso",
				"taxCode": "RCCMRZ88A52C409A"
			},
			"email": "email@test.it"
		},
		"cart": {
			"items": [{
				"refNumber": {
					"type": "codiceAvviso",
					"value": "123456789012345678"
				},
				"debtor": {
					"fullName": "Giuseppe Bianchi",
					"taxCode": "BNCGSP70A12F205X"
				},
				"payee": {
					"name": "Comune di Controguerra",
					"taxCode": "82001760675"
				},
				"subject": "TARI 2022",
				"amount": 150.00
			}],
			"amountPartial": 300.00
		},
		"noticeCode": "noticeCodeTest",
		"amount": 100
	};

	if (cartItemCount > 1) {
		const first = data.cart.items[0];
		const additionalItems = [
			{
				debtor: first.debtor,
				refNumber: { type: "IUV", value: "12345678901234567" },
				payee: { name: "Ente creditore B (test)", taxCode: "80000000002" },
				subject: "Canone (test)",
				amount: 100.00
			},
			{
				debtor: first.debtor,
				refNumber: { type: "codiceAvviso", value: "123456789012345679" },
				payee: { name: "Ente creditore C (test)", taxCode: "80000000003" },
				subject: "Diritti di segreteria (test)",
				amount: 50.00
			},
			{
				debtor: first.debtor,
				refNumber: { type: "IUV", value: "12345678901234568" },
				payee: { name: "Ente creditore D (test)", taxCode: "80000000004" },
				subject: "Servizi scolastici (test)",
				amount: 25.00
			},
			{
				debtor: first.debtor,
				refNumber: { type: "codiceAvviso", value: "123456789012345680" },
				payee: { name: "Ente creditore E (test)", taxCode: "80000000005" },
				subject: "Servizi comunali (test)",
				amount: 75.00
			}
		];
		data.cart.items = data.cart.items.concat(additionalItems.slice(0, cartItemCount - 1));
		data.cart.amountPartial = data.cart.items.reduce((total, item) => total + item.amount, 0);
		data.transaction.amount = data.cart.amountPartial + data.transaction.psp.fee.amount;
	}

	return JSON.stringify(data);
}