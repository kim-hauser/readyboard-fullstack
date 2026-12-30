const API_URL = 'http://localhost:8080/api/changes'

// GET all
export async function getChanges() {
  const response = await fetch(API_URL)

  if (!response.ok) {
    throw new Error('Failed to fetch changes')
  }

  const data = await response.json()

  return data.map((change) => ({
    ...change,
    owner: change.owner?.name ?? 'Unassigned',
    assignmentGroup: change.assignmentGroup?.name ?? 'Unassigned',
    status: change.readinessStatus?.name ?? 'Pending',
  }))
}

// GET by ID
export async function getChangeById(id) {
  const response = await fetch(`${API_URL}/${id}`)

  if (!response.ok) {
    throw new Error('Failed to fetch change')
  }

  const change = await response.json()

  return {
    ...change,
    owner: change.owner?.name ?? 'Unassigned',
    assignmentGroup: change.assignmentGroup?.name ?? 'Unassigned',
    status: change.readinessStatus?.name ?? 'Pending',
  }
}

// Helper function for EditChange to get raw data.
export async function getChangeByIdRaw(id) {
  const response = await fetch(`${API_URL}/${id}`)

  if (!response.ok) {
    throw new Error('Failed to fetch change')
  }

  return response.json()
  }

// POST (Create) Change
export async function createChange(changeData) {
  const response = await fetch(API_URL, {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    body: JSON.stringify(changeData),
  })

  //Conditional for change conflict (HTTP 409) -- if a change already exists or if a change cannot be created.
  if (!response.ok) {
    const error = new Error(
        response.status === 409
            ? `Change ${changeData.id} already exists.`
            : 'Failed to create change.'
    )

    error.status = response.status
    throw error
  }
  return response.json()
}


// PUT (Edit/Update) Change
export async function updateChange(id, changeData) {
  const response = await fetch(`${API_URL}/${id}`, {
    method: 'PUT',
    headers: {
      'Content-Type': 'application/json',
    },
    body: JSON.stringify(changeData),
  })

  if (!response.ok) {
    let message = 'Failed to update change.'

    if (response.status === 400) {
      message = 'Invalid change data or ID modification.'
    } else if (response.status === 404) {
      message = `Change ${id} was not found.`
    } else if (response.status === 409) {
      message = `Change ${changeData.id} already exists.`
    }

    const error = new Error(message)
    error.status = response.status
    throw error
  }

  return response.json()
}

// DELETE Change

export async function deleteChange(id) {
  const response = await fetch(`${API_URL}/${id}`, {
    method: 'DELETE',
  })

  if (!response.ok) {
    throw new Error('Failed to delete change')
    }
  }
