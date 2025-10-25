document.addEventListener('DOMContentLoaded', () => {
  chrome.storage.local.get(['researchNotes'], (result) => {
    if (result.researchNotes) {
      document.getElementById('notes').value = result.researchNotes;
    }
  });

  document.getElementById('runBtn').addEventListener('click', runOperation);
  document.getElementById('saveNotesBtn').addEventListener('click', saveNotes);
  document.getElementById('downloadNotesBtn').addEventListener('click', downloadNotes);
});

async function runOperation() {
  try {
    const [tab] = await chrome.tabs.query({ active: true, currentWindow: true });
    const [{ result }] = await chrome.scripting.executeScript({
      target: { tabId: tab.id },
      function: () => window.getSelection().toString()
    });

    if (!result) return showResult('Please select some text first.');

    const operation = document.getElementById('operationSelect').value;
    showResult('Processing...');

    const response = await fetch('http://localhost:8080/api/research/process', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ content: result, operation })
    });

    if (!response.ok) throw new Error(`API Error: ${response.status}`);
    const text = await response.text();

    showResult(`<strong>${operation.toUpperCase()}</strong><br>${text.replace(/\n/g, '<br>')}`);
  } catch (error) {
    showResult('Error: ' + error.message);
  }
}

function showResult(content) {
  const results = document.getElementById('results');
  results.innerHTML = `<div class="result-item"><div class="result-content">${content}</div></div>`;
}

function saveNotes() {
  const notes = document.getElementById('notes').value;
  chrome.storage.local.set({ researchNotes: notes }, () => {
    const btn = document.getElementById('saveNotesBtn');
    btn.textContent = 'Saved';1
    setTimeout(() => (btn.textContent = 'Save'), 1000);
  });
}

function downloadNotes() {
  const notes = document.getElementById('notes').value;
  const blob = new Blob([notes], { type: 'text/plain' });
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = 'research_notes.txt';
  a.click();
  URL.revokeObjectURL(url);
}
