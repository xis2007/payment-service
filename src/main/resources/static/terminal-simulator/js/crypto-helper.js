import {CompactEncrypt, importSPKI}
    from 'https://cdn.jsdelivr.net/npm/jose@6/+esm';

export const CryptoHelper = {

    async encryptPayload(plainJson, publicKeyPem) {
        const publicKey = await importSPKI(
            publicKeyPem,
            'RSA-OAEP-256'
        );

        const encoder = new TextEncoder();
        const payload = encoder.encode(plainJson);

        const jwe = new CompactEncrypt(payload);

        jwe.setProtectedHeader({
            alg: 'RSA-OAEP-256',
            enc: 'A256GCM',
            cty: 'application/json'
        });

        return await jwe.encrypt(publicKey);
    }
};