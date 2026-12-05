
const NS = "https://group8.edu/course-registration";

const SOAP_NS =
    "http://schemas.xmlsoap.org/soap/envelope/";

const escapeXml = value => String(value).replace(
    /[&<>"']/g,
    char => ({
        "&": "&amp;",
        "<": "&lt;",
        ">": "&gt;",
        '"': "&quot;",
        "'": "&apos;"
    }[char])
);

async function soapRequest(operation, fields = {}) {

    const payload = Object.entries(fields)
        .map(([key, value]) =>
            `<reg:${key}>${escapeXml(value)}</reg:${key}>`
        ).join("");

    const envelope = `
        <soapenv:Envelope
            xmlns:soapenv="${SOAP_NS}"
            xmlns:reg="${NS}">

            <soapenv:Header/>

            <soapenv:Body>
                <reg:${operation}Request>${payload}</reg:${operation}Request>
            </soapenv:Body>

        </soapenv:Envelope>
    `;

    const response = await fetch("/ws", {

        method: "POST",

        headers: {
            "Content-Type": "text/xml; charset=utf-8"
        },

        body: envelope
    });

    const xml = new DOMParser().parseFromString(
        await response.text(),
        "text/xml"
    );

    const fault = xml.getElementsByTagNameNS(
        SOAP_NS, "Fault"
    )[0];

    if (fault) {

        throw new Error(
            fault.getElementsByTagNameNS(
                "*", "faultstring"
            )[0]?.textContent || "SOAP Fault"
        );
    }

    const result = xml.getElementsByTagNameNS(
        NS, `${operation}Response`
    )[0];

    if (!response.ok || !result) {
        throw new Error("Invalid SOAP response");
    }

    return result;
}

function readField(element, name) {

    return element.getElementsByTagNameNS(
        NS, name
    )[0]?.textContent || "";
}
