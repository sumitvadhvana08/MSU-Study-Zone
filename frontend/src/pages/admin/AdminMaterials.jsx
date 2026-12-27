import React, { useState, useEffect } from 'react';
import { request, downloadFile, viewFile } from '../../api/client';
import Alert from '../../components/Alert';

const CATEGORIES = [
  { id: 'FACULTY_MATERIAL', label: 'Faculty Material', icon: '🎓' },
  { id: 'SENIOR_NOTES', label: 'Senior HandWritten Notes', icon: '✍️' },
  { id: 'PREVIOUS_YEAR_PAPERS', label: 'Previous Year Papers', icon: '📝' },
];

export default function AdminMaterials() {
  const [branches, setBranches] = useState([]);
  const [semesters, setSemesters] = useState([]);
  const [subjects, setSubjects] = useState([]);

  const [selectedBranchId, setSelectedBranchId] = useState('');
  const [selectedSemesterId, setSelectedSemesterId] = useState('');
  const [selectedSubjectId, setSelectedSubjectId] = useState('');
  const [selectedCategory, setSelectedCategory] = useState('');

  const [materials, setMaterials] = useState([]);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');
  const [downloadingId, setDownloadingId] = useState(null);
  const [viewingId, setViewingId] = useState(null);

  // Upload Modal State
  const [isUploadOpen, setIsUploadOpen] = useState(false);
  const [title, setTitle] = useState('');
  const [description, setDescription] = useState('');
  const [uploadSubjectId, setUploadSubjectId] = useState('');
  const [uploadCategory, setUploadCategory] = useState('FACULTY_MATERIAL');
  const [file, setFile] = useState(null);
  const [submitting, setSubmitting] = useState(false);

  // Edit Metadata Modal State
  const [editingMaterial, setEditingMaterial] = useState(null);
  const [editTitle, setEditTitle] = useState('');
  const [editDesc, setEditDesc] = useState('');
  const [editSubjectId, setEditSubjectId] = useState('');
  const [editCategory, setEditCategory] = useState('FACULTY_MATERIAL');

  useEffect(() => {
    loadBranches();
  }, []);

  useEffect(() => {
    if (selectedBranchId) {
      loadSemesters(selectedBranchId);
    } else {
      setSemesters([]);
      setSelectedSemesterId('');
    }
  }, [selectedBranchId]);

  useEffect(() => {
    if (selectedBranchId && selectedSemesterId) {
      loadSubjects(selectedBranchId, selectedSemesterId);
    } else {
      setSubjects([]);
      setSelectedSubjectId('');
    }
  }, [selectedBranchId, selectedSemesterId]);

  useEffect(() => {
    loadMaterials();
  }, [selectedBranchId, selectedSemesterId, selectedSubjectId, selectedCategory]);

  async function loadBranches() {
    try {
      const res = await request('/api/admin/branches');
      if (res && res.data) {
        setBranches(res.data);
      }
    } catch (err) {
      setError('Failed to load branches');
    }
  }

  async function loadSemesters(branchId) {
    try {
      const res = await request(`/api/admin/semesters?branchId=${branchId}`);
      if (res && res.data) {
        setSemesters(res.data);
      }
    } catch (err) {
      setSemesters([]);
    }
  }

  async function loadSubjects(branchId, semesterId) {
    try {
      const res = await request(`/api/admin/subjects?branchId=${branchId}&semesterId=${semesterId}`);
      if (res && res.data) {
        setSubjects(res.data);
        if (res.data.length > 0) {
          setUploadSubjectId(res.data[0].id);
        }
      }
    } catch (err) {
      setSubjects([]);
    }
  }

  async function loadMaterials() {
    try {
      setLoading(true);
      let url = '/api/admin/materials?';
      if (selectedBranchId) url += `branchId=${selectedBranchId}&`;
      if (selectedSemesterId) url += `semesterId=${selectedSemesterId}&`;
      if (selectedSubjectId) url += `subjectId=${selectedSubjectId}&`;
      if (selectedCategory) url += `materialType=${selectedCategory}&`;

      const res = await request(url);
      if (res && res.data) {
        setMaterials(res.data);
      }
    } catch (err) {
      setError(err.message || 'Failed to load study materials');
    } finally {
      setLoading(false);
    }
  }

  async function handleUploadSubmit(e) {
    e.preventDefault();
    setError('');
    setSuccess('');

    if (!file) {
      setError('Please choose a valid PDF or PPT/PPTX file to upload');
      return;
    }

    const lowerName = file.name.toLowerCase();
    if (!lowerName.endsWith('.pdf') && !lowerName.endsWith('.ppt') && !lowerName.endsWith('.pptx')) {
      setError('Only PDF documents (.pdf) and PowerPoint presentations (.ppt, .pptx) are accepted');
      return;
    }

    setSubmitting(true);
    try {
      const formData = new FormData();
      formData.append('title', title);
      if (description) formData.append('description', description);
      formData.append('subjectId', uploadSubjectId);
      formData.append('materialType', uploadCategory);
      formData.append('file', file);

      await request('/api/admin/materials', {
        method: 'POST',
        body: formData,
      });

      setSuccess(`Study material '${title}' uploaded successfully!`);
      setIsUploadOpen(false);
      setTitle('');
      setDescription('');
      setUploadCategory('FACULTY_MATERIAL');
      setFile(null);
      await loadMaterials();
    } catch (err) {
      setError(err.message || 'Upload failed');
    } finally {
      setSubmitting(false);
    }
  }

  function openEditModal(mat) {
    setEditingMaterial(mat);
    setEditTitle(mat.title);
    setEditDesc(mat.description || '');
    setEditSubjectId(mat.subjectId);
    setEditCategory(mat.materialType || 'FACULTY_MATERIAL');
  }

  async function handleEditSubmit(e) {
    e.preventDefault();
    setError('');
    setSuccess('');
    setSubmitting(true);

    try {
      await request(`/api/admin/materials/${editingMaterial.id}`, {
        method: 'PUT',
        body: JSON.stringify({
          title: editTitle,
          description: editDesc,
          subjectId: Number(editSubjectId),
          materialType: editCategory,
        }),
      });

      setSuccess(`Material '${editTitle}' updated successfully`);
      setEditingMaterial(null);
      await loadMaterials();
    } catch (err) {
      setError(err.message || 'Update failed');
    } finally {
      setSubmitting(false);
    }
  }

  async function handleDelete(id, title) {
    if (!window.confirm(`Are you sure you want to delete '${title}'? The physical file will also be permanently deleted from the server!`)) {
      return;
    }

    try {
      await request(`/api/admin/materials/${id}`, { method: 'DELETE' });
      setSuccess(`Study material '${title}' deleted successfully`);
      await loadMaterials();
    } catch (err) {
      setError(err.message || 'Failed to delete study material');
    }
  }

  async function handleDownload(mat) {
    try {
      setDownloadingId(mat.id);
      await downloadFile(`/api/admin/materials/${mat.id}/download`, mat.fileName);
    } catch (err) {
      alert(`Download failed: ${err.message}`);
    } finally {
      setDownloadingId(null);
    }
  }

  async function handleView(mat) {
    try {
      setViewingId(mat.id);
      await viewFile(`/api/admin/materials/${mat.id}/view`);
    } catch (err) {
      alert(`Unable to open document: ${err.message}`);
    } finally {
      setViewingId(null);
    }
  }

  function getFileTypeBadge(fileName) {
    if (!fileName) return null;
    const lower = fileName.toLowerCase();
    if (lower.endsWith('.pdf')) {
      return (
        <span style={{
          backgroundColor: '#ef4444',
          color: '#ffffff',
          fontSize: '0.68rem',
          fontWeight: 800,
          padding: '2px 6px',
          borderRadius: '4px',
          display: 'inline-block',
          marginRight: '6px'
        }}>
          PDF
        </span>
      );
    }
    if (lower.endsWith('.pptx') || lower.endsWith('.ppt')) {
      return (
        <span style={{
          backgroundColor: '#ea580c',
          color: '#ffffff',
          fontSize: '0.68rem',
          fontWeight: 800,
          padding: '2px 6px',
          borderRadius: '4px',
          display: 'inline-block',
          marginRight: '6px'
        }}>
          PPT
        </span>
      );
    }
    return null;
  }

  function getCategoryBadge(type) {
    switch (type) {
      case 'SENIOR_NOTES':
        return (
          <span style={{
            background: '#f3e8ff',
            color: '#7e22ce',
            fontSize: '0.72rem',
            fontWeight: 700,
            padding: '2px 8px',
            borderRadius: '6px',
            display: 'inline-block'
          }}>
            ✍️ Senior Notes
          </span>
        );
      case 'PREVIOUS_YEAR_PAPERS':
        return (
          <span style={{
            background: '#fef3c7',
            color: '#b45309',
            fontSize: '0.72rem',
            fontWeight: 700,
            padding: '2px 8px',
            borderRadius: '6px',
            display: 'inline-block'
          }}>
            📝 PYQ Paper
          </span>
        );
      case 'FACULTY_MATERIAL':
      default:
        return (
          <span style={{
            background: '#e0f2fe',
            color: '#0369a1',
            fontSize: '0.72rem',
            fontWeight: 700,
            padding: '2px 8px',
            borderRadius: '6px',
            display: 'inline-block'
          }}>
            🎓 Faculty Material
          </span>
        );
    }
  }

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">📁 Study Materials Management</h1>
          <p className="page-subtitle">
            Upload, inspect, update, and manage Faculty Materials, Senior Notes, and Previous Year Papers (PDF & PPT)
          </p>
        </div>
        <button onClick={() => setIsUploadOpen(true)} className="btn btn-primary btn-sm">
          + Upload Material (PDF / PPT)
        </button>
      </div>

      <Alert type="success" message={success} onClose={() => setSuccess('')} />
      <Alert type="danger" message={error} onClose={() => setError('')} />

      {/* Filter Bar with Category Filter */}
      <div className="card" style={{ marginBottom: '20px', padding: '16px 20px' }}>
        <div className="form-row">
          <div className="form-group" style={{ margin: 0 }}>
            <label className="form-label">Branch</label>
            <select
              className="form-control"
              value={selectedBranchId}
              onChange={(e) => {
                setSelectedBranchId(e.target.value);
                setSelectedSemesterId('');
                setSelectedSubjectId('');
              }}
            >
              <option value="">All Branches</option>
              {branches.map((b) => (
                <option key={b.id} value={b.id}>{b.name}</option>
              ))}
            </select>
          </div>

          <div className="form-group" style={{ margin: 0 }}>
            <label className="form-label">Semester</label>
            <select
              className="form-control"
              value={selectedSemesterId}
              onChange={(e) => {
                setSelectedSemesterId(e.target.value);
                setSelectedSubjectId('');
              }}
              disabled={!selectedBranchId}
            >
              <option value="">All Semesters</option>
              {semesters.map((s) => (
                <option key={s.id} value={s.id}>Semester {s.semesterNumber}</option>
              ))}
            </select>
          </div>

          <div className="form-group" style={{ margin: 0 }}>
            <label className="form-label">Subject</label>
            <select
              className="form-control"
              value={selectedSubjectId}
              onChange={(e) => setSelectedSubjectId(e.target.value)}
              disabled={!selectedSemesterId}
            >
              <option value="">All Subjects</option>
              {subjects.map((sub) => (
                <option key={sub.id} value={sub.id}>{sub.code} - {sub.name}</option>
              ))}
            </select>
          </div>

          <div className="form-group" style={{ margin: 0 }}>
            <label className="form-label">Category</label>
            <select
              className="form-control"
              value={selectedCategory}
              onChange={(e) => setSelectedCategory(e.target.value)}
            >
              <option value="">All 3 Categories</option>
              {CATEGORIES.map((cat) => (
                <option key={cat.id} value={cat.id}>
                  {cat.icon} {cat.label}
                </option>
              ))}
            </select>
          </div>
        </div>
      </div>

      {loading ? (
        <div style={{ textAlign: 'center', padding: '40px', color: '#64748b' }}>Loading study materials...</div>
      ) : (
        <div className="table-responsive">
          <table className="table">
            <thead>
              <tr>
                <th style={{ width: '55px' }}>ID</th>
                <th>Title & Description</th>
                <th>Category</th>
                <th>Subject & Department</th>
                <th>File Size</th>
                <th>Uploaded By</th>
                <th style={{ width: '250px', textAlign: 'right' }}>Actions</th>
              </tr>
            </thead>
            <tbody>
              {materials.length === 0 ? (
                <tr>
                  <td colSpan="7" style={{ textAlign: 'center', padding: '36px', color: '#94a3b8' }}>
                    No materials found. Click "+ Upload Material (PDF / PPT)" to upload.
                  </td>
                </tr>
              ) : (
                materials.map((mat) => (
                  <tr key={mat.id}>
                    <td>#{mat.id}</td>
                    <td>
                      <div style={{ display: 'flex', alignItems: 'center' }}>
                        {getFileTypeBadge(mat.fileName)}
                        <span style={{ fontWeight: 600, color: '#0b3c5d' }}>{mat.title}</span>
                      </div>
                      <div style={{ fontSize: '0.8rem', color: '#64748b', marginTop: '2px' }}>{mat.description || '—'}</div>
                      <div style={{ fontSize: '0.74rem', color: '#94a3b8', marginTop: '2px' }}>📄 {mat.fileName}</div>
                    </td>
                    <td>
                      {getCategoryBadge(mat.materialType)}
                    </td>
                    <td>
                      <div><span className="badge badge-primary">{mat.subjectCode}</span> {mat.subjectName}</div>
                      <div style={{ fontSize: '0.78rem', color: '#94a3b8' }}>{mat.branchName} · Sem {mat.semesterNumber}</div>
                    </td>
                    <td style={{ fontSize: '0.85rem' }}>{(mat.fileSize / (1024 * 1024)).toFixed(2)} MB</td>
                    <td style={{ fontSize: '0.85rem' }}>{mat.uploaderName}</td>
                    <td style={{ textAlign: 'right' }}>
                      <div style={{ display: 'inline-flex', gap: '6px' }}>
                        <button
                          type="button"
                          onClick={() => handleView(mat)}
                          disabled={viewingId === mat.id}
                          className="btn-action-view btn-sm"
                          title="Open or preview in browser tab"
                        >
                          {viewingId === mat.id ? '...' : '👁️ View'}
                        </button>
                        <button
                          type="button"
                          onClick={() => handleDownload(mat)}
                          disabled={downloadingId === mat.id}
                          className="btn-action-download btn-sm"
                          title="Download document to device"
                        >
                          {downloadingId === mat.id ? '...' : '⬇️ Download'}
                        </button>
                        <button onClick={() => openEditModal(mat)} className="btn btn-secondary btn-sm" title="Edit Metadata">
                          ✏️
                        </button>
                        <button onClick={() => handleDelete(mat.id, mat.title)} className="btn btn-danger btn-sm" title="Delete Material">
                          🗑️
                        </button>
                      </div>
                    </td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
      )}

      {/* Upload Modal */}
      {isUploadOpen && (
        <div className="modal-overlay">
          <div className="modal-content">
            <div className="modal-header">
              <h3 style={{ margin: 0, color: '#0b3c5d' }}>Upload Study Material (PDF or PPT/PPTX)</h3>
              <button onClick={() => setIsUploadOpen(false)} className="modal-close">×</button>
            </div>

            <form onSubmit={handleUploadSubmit}>
              <div className="form-group">
                <label className="form-label">Material Category (3-Tier Organization)</label>
                <select
                  className="form-control"
                  required
                  value={uploadCategory}
                  onChange={(e) => setUploadCategory(e.target.value)}
                >
                  <option value="FACULTY_MATERIAL">🎓 1. Faculty Material (Official Slides / Lecture Notes)</option>
                  <option value="SENIOR_NOTES">✍️ 2. Senior HandWritten Notes</option>
                  <option value="PREVIOUS_YEAR_PAPERS">📝 3. Previous Year Papers (PYQs)</option>
                </select>
              </div>

              <div className="form-group">
                <label className="form-label">Material Title</label>
                <input
                  type="text"
                  required
                  className="form-control"
                  placeholder="e.g. Unit 2 Trees & AVL Lecture Slides"
                  value={title}
                  onChange={(e) => setTitle(e.target.value)}
                />
              </div>

              <div className="form-group">
                <label className="form-label">Description (Optional)</label>
                <textarea
                  className="form-control"
                  placeholder="e.g. Verified classroom notes covering AVL trees, Red-Black trees, and heaps..."
                  value={description}
                  onChange={(e) => setDescription(e.target.value)}
                />
              </div>

              <div className="form-group">
                <label className="form-label">Assign to Subject</label>
                <select
                  className="form-control"
                  required
                  value={uploadSubjectId}
                  onChange={(e) => setUploadSubjectId(e.target.value)}
                >
                  <option value="">Select Target Subject</option>
                  {subjects.map((sub) => (
                    <option key={sub.id} value={sub.id}>
                      {sub.code} - {sub.name}
                    </option>
                  ))}
                </select>
                {subjects.length === 0 && (
                  <span style={{ fontSize: '0.78rem', color: '#ef4444' }}>
                    Please select a branch and semester with active subjects in the filter bar first.
                  </span>
                )}
              </div>

              <div className="form-group">
                <label className="form-label">Select Document (PDF, PPT, or PPTX — Max 20 MB)</label>
                <input
                  type="file"
                  accept=".pdf,.ppt,.pptx,application/pdf,application/vnd.ms-powerpoint,application/vnd.openxmlformats-officedocument.presentationml.presentation"
                  required
                  className="form-control"
                  onChange={(e) => setFile(e.target.files[0] || null)}
                />
                <span style={{ fontSize: '0.75rem', color: '#64748b' }}>
                  Accepts genuine PDF (.pdf) and PowerPoint presentations (.ppt, .pptx) up to 20 MB.
                </span>
              </div>

              <div style={{ display: 'flex', justifyContent: 'flex-end', gap: '10px', marginTop: '20px' }}>
                <button type="button" onClick={() => setIsUploadOpen(false)} className="btn btn-secondary">
                  Cancel
                </button>
                <button
                  type="submit"
                  disabled={submitting || !uploadSubjectId}
                  className="btn btn-primary"
                >
                  {submitting ? 'Verifying & Uploading...' : 'Upload Material'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Edit Metadata Modal */}
      {editingMaterial && (
        <div className="modal-overlay">
          <div className="modal-content">
            <div className="modal-header">
              <h3 style={{ margin: 0, color: '#0b3c5d' }}>Edit Material Metadata</h3>
              <button onClick={() => setEditingMaterial(null)} className="modal-close">×</button>
            </div>

            <form onSubmit={handleEditSubmit}>
              <div className="form-group">
                <label className="form-label">Material Category</label>
                <select
                  className="form-control"
                  required
                  value={editCategory}
                  onChange={(e) => setEditCategory(e.target.value)}
                >
                  <option value="FACULTY_MATERIAL">🎓 1. Faculty Material</option>
                  <option value="SENIOR_NOTES">✍️ 2. Senior HandWritten Notes</option>
                  <option value="PREVIOUS_YEAR_PAPERS">📝 3. Previous Year Papers</option>
                </select>
              </div>

              <div className="form-group">
                <label className="form-label">Title</label>
                <input
                  type="text"
                  required
                  className="form-control"
                  value={editTitle}
                  onChange={(e) => setEditTitle(e.target.value)}
                />
              </div>

              <div className="form-group">
                <label className="form-label">Description</label>
                <textarea
                  className="form-control"
                  value={editDesc}
                  onChange={(e) => setEditDesc(e.target.value)}
                />
              </div>

              <div className="form-group">
                <label className="form-label">Subject</label>
                <select
                  className="form-control"
                  required
                  value={editSubjectId}
                  onChange={(e) => setEditSubjectId(e.target.value)}
                >
                  {subjects.map((sub) => (
                    <option key={sub.id} value={sub.id}>
                      {sub.code} - {sub.name}
                    </option>
                  ))}
                </select>
              </div>

              <div style={{ display: 'flex', justifyContent: 'flex-end', gap: '10px', marginTop: '20px' }}>
                <button type="button" onClick={() => setEditingMaterial(null)} className="btn btn-secondary">
                  Cancel
                </button>
                <button type="submit" disabled={submitting} className="btn btn-primary">
                  {submitting ? 'Saving...' : 'Save Changes'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
