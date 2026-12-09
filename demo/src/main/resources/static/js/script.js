const sendSOAPRequest = async (owner, repo, limit) => {
    const url = "http://localhost:8080/ws";
    const body = `<?xml version="1.0" encoding="utf-8"?>
<soap:Envelope xmlns:soap="http://schemas.xmlsoap.org/soap/envelope/">
  <soap:Body>
    <GetReleasesRequest xmlns="http://release.seer.com">
      <owner>${owner}</owner>
      <repo>${repo}</repo>
      <limit>${limit}</limit>
    </GetReleasesRequest>
  </soap:Body>
</soap:Envelope>`
    const headers = {
        "Content-Type": "text/xml; charset=utf-8",
        "SOAPAction": '""'
    };
    const options = {
        method: "POST",
        headers: headers,
        body: body
    }

    try {
        return await fetch(url, options).then(x => x.text());
    } catch (error) {
        console.error(error.message);
        return;
    }
}

const parseXMLToObj = (text) => {
    const parser = new DOMParser();
    const xmlDoc = parser.parseFromString(text, "text/xml");
    if (xmlDoc.querySelector("parsererror")) {
        throw new Error("Failed to parse SOAP XML: " + parserError.textContent);
    }

    return xmlDoc;
}

const parseDatetime = (datetimeObj) => {
    const pad = (num) => String(num).padStart(2, "0");

    const year = datetimeObj.getFullYear();
    const month = pad(datetimeObj.getMonth() + 1); // getMonth() is 0-indexed
    const day = pad(datetimeObj.getDate());

    return `${year}-${month}-${day}`;
}

const getReleases = async (button) => {
    const owner = document.getElementById("owner").value.trim();
    const repo = document.getElementById("repo").value.trim();
    const limit = document.getElementById("limit").value;
    
    if (!owner || !repo || !limit) {
        alert("Please define all required fields");
        return;
    }
    
    try {
        button.disabled = true;
        button.style.setProperty('--hover-cursor', 'progress');
        let text = await sendSOAPRequest(owner, repo, limit);
        let xmlDoc = parseXMLToObj(text);
        let releases = Array.from(xmlDoc.getElementsByTagNameNS("*", "release"));
        console.log(`SHOWING ${limit} or less RELEASES FROM REPO ${repo} (OWNER: ${owner})`)
        releases.forEach(release => {
            let _asset_limit = 3;
            console.log(`
    
                |=================================
                  Release name: ${release.getElementsByTagNameNS("*", "name")[0].textContent} 
                  Release id: ${release.getElementsByTagNameNS("*", "id")[0].textContent} 
                  Date released: ${parseDatetime(new Date(release.getElementsByTagNameNS("*", "publishedAt")[0].textContent))}
                  Release URL: ${release.getElementsByTagNameNS("*", "htmlUrl")[0].textContent} 
    
                  ASSETS (showing ${_asset_limit} or less)`);
                  for (const asset of Array.from(release.getElementsByTagNameNS("*", "asset"))) {
                    if (_asset_limit === 0) break;
                    console.log(`${asset.getElementsByTagNameNS("*", "fileName")[0].textContent}
                    LINK: ${asset.getElementsByTagNameNS("*", "downloadUrl")[0].textContent}`)
                    _asset_limit--;
                  }
            console.log(`
                |=================================`);    
        });
    } finally {
        button.disabled = false
        button.style.setProperty('--hover-cursor', 'pointer');
    }
}