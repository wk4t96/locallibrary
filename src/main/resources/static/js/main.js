// Generic Sorting Function
let tableSortStates = {}; // Stores { tableId: { col: n, dir: 'asc' } }

function sortTableGeneric(tableId, n) {
    const table = document.getElementById(tableId);
    if (!table) return;

    const tbody = table.tBodies[0];
    const rows = Array.from(tbody.rows);
    if (rows.length === 0 || (rows.length === 1 && rows[0].cells.length < 2)) return; // Empty or "No items" row

    if (!tableSortStates[tableId]) {
        tableSortStates[tableId] = { col: -1, dir: 'asc' };
    }

    const state = tableSortStates[tableId];

    // Toggle direction
    if (state.col === n) {
        state.dir = state.dir === 'asc' ? 'desc' : 'asc';
    } else {
        state.dir = 'asc';
        state.col = n;
    }

    // Update Icons
    const headers = table.querySelectorAll('thead th i');
    headers.forEach(icon => {
        icon.className = 'bi bi-arrow-down-up small text-muted';
    });

    const th = table.querySelectorAll('thead th')[n];
    const currentIcon = th.querySelector('.bi-arrow-down-up, .bi-sort-down, .bi-sort-up');
    if (currentIcon) {
        currentIcon.className = state.dir === 'asc' ? 'bi bi-sort-down' : 'bi bi-sort-up';
    }

    const sortedRows = rows.sort((a, b) => {
        let valA = a.cells[n].getAttribute('data-sort-value') || a.cells[n].innerText.trim();
        let valB = b.cells[n].getAttribute('data-sort-value') || b.cells[n].innerText.trim();

        if (state.dir === 'asc') {
            return valA.localeCompare(valB, 'zh-Hant', { sensitivity: 'accent', numeric: true });
        } else {
            return valB.localeCompare(valA, 'zh-Hant', { sensitivity: 'accent', numeric: true });
        }
    });

    // Re-append sorted rows
    while (tbody.firstChild) {
        tbody.removeChild(tbody.firstChild);
    }
    tbody.append(...sortedRows);
}

// Alias for backwards compatibility if needed, but we'll try to convert everything to sortTableGeneric
function sortTable(tableId, n) {
    sortTableGeneric(tableId, n);
}
